package com.bbva.cgmp.co.jsprk.diat03np0l02.v00;

import com.bbva.cgmp.co.jsprk.diat03np0l02.v00.model.Constants;
import com.bbva.lrba.spark.test.LRBASparkTest;
import com.bbva.lrba.spark.wrapper.DatasetUtils;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.RowFactory;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.StructField;
import org.apache.spark.sql.types.StructType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TransformerTest extends LRBASparkTest {

    private Transformer transformer;

    @BeforeEach
    void setUp() {
        this.transformer = new Transformer();
    }

    @Test
    void transform_Output() {
        StructType schemaTantia = DataTypes.createStructType(
               new StructField[]{
                         DataTypes.createStructField(Constants.CUSTOMER_ID_TANTIA, DataTypes.StringType, false),
                         DataTypes.createStructField(Constants.CURRENT_SEGMENT_ID_TANTIA, DataTypes.StringType, false),
                         DataTypes.createStructField("fecha", DataTypes.StringType, false),
                         DataTypes.createStructField(Constants.MARCA_REMOTO, DataTypes.StringType, false),
               });
        Row firstTantiaRow = RowFactory.create("00011347","82100","2024-06-01 00:00:00","no");
        Row secondTantiaRow = RowFactory.create("00011349","82100","2024-06-01 00:00:00","si");
        Row tirdTaniaRow = RowFactory.create("00011348","82100","2024-06-01 00:00:00","no");


        final List<Row> tantiaRows = Arrays.asList(firstTantiaRow, secondTantiaRow, tirdTaniaRow);

        StructType schemaOracle = DataTypes.createStructType(
                new StructField[]{
                        DataTypes.createStructField("RECORD_SEQUENTIAL_ID", DataTypes.StringType, false),
                        DataTypes.createStructField(Constants.CUSTOMER_ID, DataTypes.StringType, false),
                        DataTypes.createStructField(Constants.CUST_REMOTE_STATUS_MARK_TYPE, DataTypes.StringType, false),
                        DataTypes.createStructField(Constants.CURRENT_SEGMENT_ID, DataTypes.StringType, false),
                        DataTypes.createStructField(Constants.USER_AUDIT_ID, DataTypes.StringType, false),
                        DataTypes.createStructField(Constants.AUDIT_DATE, DataTypes.StringType, false),


                });
        Row firstRow = RowFactory.create("01", "00011347","82100", "S","T048319", "2024-06-01");
        Row secondRow = RowFactory.create("02", "00011349","82100", "S","T048319", "2024-06-01");
        Row thirdRow = RowFactory.create("03", "00011348","82100", "S","T048319", "2024-06-01");

        final List<Row> oracleRows = Arrays.asList(firstRow, secondRow, thirdRow);

        DatasetUtils<Row> datasetUtilsTantia = new DatasetUtils<>();
        Dataset<Row> datasetTantia = datasetUtilsTantia.createDataFrame(tantiaRows, schemaTantia);

        DatasetUtils<Row> datasetUtilsOracle = new DatasetUtils<>();
        Dataset<Row> datasetOracle = datasetUtilsOracle.createDataFrame(oracleRows , schemaOracle);

        Map<String, Dataset<Row>> sourceMap = new HashMap<>();
        sourceMap.put(Constants.TANTIA_ALIAS, datasetTantia);
        sourceMap.put(Constants.ORACLE_ALIAS, datasetOracle);

        final Map<String, Dataset<Row>> datasetMap = this.transformer.transform(sourceMap);

        assertNotNull(datasetMap);
        assertEquals(1, datasetMap.size());

        Dataset<Row> returnedDs = datasetMap.get(Constants.OUTPUT_ALIAS);

        assertEquals(3, returnedDs.count());

        Row firstReturnedRow = returnedDs.collectAsList().get(1);
        assertEquals("00011348", firstReturnedRow.getAs(Constants.CUSTOMER_ID));
        assertEquals("N", firstReturnedRow.getAs(Constants.CUST_REMOTE_STATUS_MARK_TYPE));
        assertEquals("82100", firstReturnedRow.getAs(Constants.CURRENT_SEGMENT_ID));
        assertEquals("T048319", firstReturnedRow.getAs(Constants.USER_AUDIT_ID));
        assertEquals("2024-06-01 00:00:00", firstReturnedRow.getAs(Constants.AUDIT_DATE));

    }

}