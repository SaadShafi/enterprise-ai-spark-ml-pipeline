package com.saadshafi.enterpriseai.sparkml;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.count;
import static org.apache.spark.sql.functions.current_timestamp;
import static org.apache.spark.sql.functions.lit;
import static org.apache.spark.sql.functions.round;
import static org.apache.spark.sql.functions.sum;
import static org.apache.spark.sql.functions.to_date;
import static org.apache.spark.sql.functions.expr;
import static org.apache.spark.sql.functions.try_to_timestamp;
import static org.apache.spark.sql.functions.when;

import org.apache.spark.sql.Column;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SaveMode;
import org.apache.spark.sql.SparkSession;

/**
 * Bronze -> silver -> gold on Apache Spark. Usage:
 * {@code MedallionJob <raw-csv-path> <lakehouse-root> <batch-id>}.
 */
public final class MedallionJob {

    private MedallionJob() {
    }

    /** Data-quality rule as a Spark column expression: true when the row is valid. */
    static Column validRow() {
        return col("trip_id").isNotNull()
                .and(col("zone").isNotNull())
                .and(try_to_timestamp(col("pickup_at")).isNotNull())
                .and(try_to_timestamp(col("dropoff_at")).isNotNull())
                .and(expr("try_cast(fare AS DOUBLE)").between(0, 1000))
                .and(expr("try_cast(tip AS DOUBLE)").between(0, 500))
                .and(expr("try_cast(distance_km AS DOUBLE)").between(0, 200))
                .and(col("payment_type").isin("card", "cash"));
    }

    public static Dataset<Row> bronze(SparkSession spark, String csvPath, String batchId) {
        return spark.read().option("header", "true").csv(csvPath)
                .withColumn("_batch_id", lit(batchId))
                .withColumn("_ingested_at", current_timestamp());
    }

    public static Dataset<Row> silver(Dataset<Row> bronze) {
        return bronze.dropDuplicates("trip_id")
                .filter(validRow())
                .withColumn("pickup_at", try_to_timestamp(col("pickup_at")))
                .withColumn("dropoff_at", try_to_timestamp(col("dropoff_at")))
                .withColumn("fare", expr("try_cast(fare AS DOUBLE)"))
                .withColumn("tip", expr("try_cast(tip AS DOUBLE)"))
                .withColumn("distance_km", expr("try_cast(distance_km AS DOUBLE)"))
                .filter(col("dropoff_at").gt(col("pickup_at")));
    }

    public static Dataset<Row> quarantine(Dataset<Row> bronze) {
        return bronze.filter(when(validRow(), lit(false)).otherwise(lit(true)));
    }

    public static Dataset<Row> gold(Dataset<Row> silver) {
        return silver.withColumn("day", to_date(col("pickup_at")))
                .groupBy("day", "zone")
                .agg(count("trip_id").alias("trips"), round(sum("fare"), 2).alias("revenue"),
                        round(sum("tip"), 2).alias("tips"))
                .withColumn("tip_rate", round(col("tips").divide(col("revenue")), 4));
    }

    public static void main(String[] args) throws java.io.IOException {
        if (args.length != 3 || !args[2].matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("usage: MedallionJob <raw-csv> <lakehouse-root> <batch-id>");
        }
        try (SparkSession spark = SparkSession.builder().appName("medallion-job").getOrCreate()) {
            String root = args[1];
            Dataset<Row> bronze = bronze(spark, args[0], args[2]);
            bronze.write().mode(SaveMode.Append).parquet(root + "/bronze");
            Dataset<Row> silver = silver(bronze);
            silver.write().mode(SaveMode.Append).partitionBy("zone").parquet(root + "/silver");
            quarantine(bronze).write().mode(SaveMode.Append).parquet(root + "/quarantine");
            gold(spark.read().parquet(root + "/silver")).write().mode(SaveMode.Overwrite)
                    .parquet(root + "/gold/daily_zone_revenue");
        }
    }
}
