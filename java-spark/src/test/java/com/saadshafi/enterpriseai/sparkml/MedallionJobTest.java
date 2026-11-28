package com.saadshafi.enterpriseai.sparkml;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MedallionJobTest {

    private static SparkSession spark;

    @BeforeAll
    static void start() {
        spark = SparkSession.builder().master("local[1]").appName("test")
                .config("spark.ui.enabled", "false").config("spark.sql.shuffle.partitions", "1").getOrCreate();
    }

    @AfterAll
    static void stop() {
        spark.stop();
    }

    @Test
    void cleansAndAggregates(@TempDir Path dir) throws Exception {
        Path csv = dir.resolve("raw.csv");
        Files.write(csv, List.of(
                "trip_id,pickup_at,dropoff_at,zone,distance_km,fare,tip,payment_type",
                "T1,2026-01-15 08:00:00,2026-01-15 08:20:00,Queens,5.0,20.0,3.0,card",
                "T1,2026-01-15 08:00:00,2026-01-15 08:20:00,Queens,5.0,20.0,3.0,card",
                "T2,2026-01-15 09:00:00,2026-01-15 09:10:00,Queens,2.0,10.0,0.0,cash",
                "T3,not-a-date,2026-01-15 09:10:00,Queens,2.0,10.0,0.0,cash",
                "T4,2026-01-15 10:00:00,2026-01-15 10:10:00,,2.0,10.0,0.0,cash",
                "T5,2026-01-15 11:00:00,2026-01-15 11:10:00,Bronx,2.0,-5.0,0.0,cash",
                "T6,2026-01-15 12:00:00,2026-01-15 12:10:00,Bronx,2.0,8.0,0.0,crypto"));
        Dataset<Row> bronze = MedallionJob.bronze(spark, csv.toString(), "b1");
        Dataset<Row> silver = MedallionJob.silver(bronze);
        assertEquals(2, silver.count());
        assertEquals(4, MedallionJob.quarantine(bronze).count());
        Row gold = MedallionJob.gold(silver).collectAsList().get(0);
        assertEquals(2L, gold.<Long>getAs("trips"));
        assertEquals(30.0, gold.<Double>getAs("revenue"), 1e-9);
    }
}
