package com.bbva.cgmp.co.jsprk.diat03np0l02.v00;

import com.bbva.cgmp.co.jsprk.diat03np0l02.v00.model.Constants;
import com.bbva.lrba.spark.transformers.Transform;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.functions;

import java.util.HashMap;
import java.util.Map;

import static org.apache.spark.sql.functions.col;

public class Transformer implements Transform {

    @Override
    public Map<String, Dataset<Row>> transform(Map<String, Dataset<Row>> datasetsFromRead) {
        Map<String, Dataset<Row>> datasetsToWrite = new HashMap<>();


        // Dataset que transforma los valores de la columna MARCA_REMOTO de Tantia:
        // - Si es "si", lo convierte a "S"
        // - Si es "no", lo convierte a "N"
        Dataset<Row> datasetTantia = datasetsFromRead.get(Constants.TANTIA_ALIAS).withColumn(Constants.MARCA_REMOTO, functions
                    .when(col(Constants.MARCA_REMOTO).equalTo("si"), "S")
                    .when(col(Constants.MARCA_REMOTO).equalTo("no"),"N"));

        // Dataset que obtiene los datos originales provenientes de Oracle sin transformación.
        Dataset<Row> datasetOracle = datasetsFromRead.get(Constants.ORACLE_ALIAS);

        // Dataset que realiza un join externo completo (full_outer) entre Tantia y Oracle
        // usando como clave el identificador de cliente de ambos orígenes.
        Dataset<Row> joined = datasetTantia.join(datasetOracle, datasetTantia.col(Constants.CUSTOMER_ID_TANTIA).equalTo(
                datasetOracle.col(Constants.CUSTOMER_ID)), "full_outer");

        // Dataset que consolida la información de Tantia y Oracle:
        // - Prioriza el identificador de Tantia, si no existe usa el de Oracle (CUSTOMER_ID_AUX)
        // - Calcula la marca remota según la lógica de negocio (MARCA_REMOTO_AUX)
        // - Toma el usuario auditor de Oracle o un valor por defecto (USER_AUDIT_ID_AUX)
        // - Toma la fecha de Tantia o de Oracle, y la formatea (AUDIT_DATE_AUX)
        // - Selecciona y renombra las columnas para el resultado final
        Dataset<Row> datasetToSave = joined.withColumn(
                "CUSTOMER_ID_AUX",
                functions.coalesce(datasetTantia.col(Constants.CUSTOMER_ID_TANTIA), datasetOracle.col(Constants.CUSTOMER_ID)))
                .withColumn("MARCA_REMOTO_AUX",
                        functions.when(datasetTantia.col(Constants.CUSTOMER_ID_TANTIA).isNotNull().and(datasetOracle.col(Constants.CUSTOMER_ID).isNull()),
                                datasetTantia.col(Constants.MARCA_REMOTO)) // Separa los que estan en tantia y no en oracle:
                                .when(datasetTantia.col(Constants.CUSTOMER_ID_TANTIA).equalTo(datasetOracle.col(Constants.CUSTOMER_ID)),
                                        functions.when(datasetTantia.col(Constants.MARCA_REMOTO).equalTo("S"),
                                                        functions.when(datasetOracle.col(Constants.CUST_REMOTE_STATUS_MARK_TYPE).notEqual("S"), "S")
                                                                .otherwise(datasetOracle.col(Constants.CUST_REMOTE_STATUS_MARK_TYPE)))
                                                        .when(datasetTantia.col(Constants.MARCA_REMOTO).equalTo("N"),
                                                                functions.when(datasetOracle.col(Constants.CUST_REMOTE_STATUS_MARK_TYPE).notEqual("N"), "N")
                                                                        .otherwise(datasetOracle.col(Constants.CUST_REMOTE_STATUS_MARK_TYPE)))
                                                .otherwise(datasetOracle.col(Constants.CUST_REMOTE_STATUS_MARK_TYPE)) // Si en tantia y oracle coinciden, se mantiene la marca de oracle
                                )
                                .otherwise("NO-COINCIDEN")
                ).withColumn("CURRENT_SEGMENT_ID_AUX",
                        functions.coalesce(datasetTantia.col(Constants.CURRENT_SEGMENT_ID_TANTIA), datasetOracle.col(Constants.CURRENT_SEGMENT_ID)))
                .withColumn("USER_AUDIT_ID_AUX",
                        functions.coalesce(datasetOracle.col(Constants.USER_AUDIT_ID), functions.lit(Constants.DEFAULT_USER_AUDIT_ID)))
                .withColumn(Constants.AUDIT_DATE_AUX,
                        functions.coalesce(datasetTantia.col("fecha"), datasetOracle.col(Constants.AUDIT_DATE)))
                .withColumn(Constants.AUDIT_DATE_AUX,
                        functions.date_format(col(Constants.AUDIT_DATE_AUX),Constants.DATE_FORMAT))
                .select(col("CUSTOMER_ID_AUX").as(Constants.CUSTOMER_ID),
                        col("MARCA_REMOTO_AUX").as(Constants.CUST_REMOTE_STATUS_MARK_TYPE),
                        col("CURRENT_SEGMENT_ID_AUX").as(Constants.CURRENT_SEGMENT_ID),
                        col("USER_AUDIT_ID_AUX").as(Constants.USER_AUDIT_ID),
                        col(Constants.AUDIT_DATE_AUX).as(Constants.AUDIT_DATE));

        // Dataset final que filtra los registros para excluir aquellos donde la marca remota no coincide.
        Dataset<Row> datasetFinal = datasetToSave.filter(col(Constants.CUST_REMOTE_STATUS_MARK_TYPE).notEqual("NO-COINCIDEN"));

        // Agrega el dataset final al mapa de salida para su posterior escritura.
        datasetsToWrite.put(Constants.OUTPUT_ALIAS, datasetFinal.toDF());

        return datasetsToWrite;
    }

}