package de.unimuenster.imi.fhir.sqlonfhir2.storage

import org.apache.parquet.column.ParquetProperties
import org.apache.parquet.example.data.simple.SimpleGroupFactory
import org.apache.parquet.hadoop.example.ExampleParquetWriter
import org.apache.parquet.io.LocalOutputFile
import org.apache.parquet.schema.LogicalTypeAnnotation
import org.apache.parquet.schema.MessageTypeParser
import org.apache.parquet.schema.Types
import java.io.File
import java.io.IOException
import java.nio.file.Path
import java.nio.file.Paths
import org.apache.parquet.schema.Type.Repetition.*
import org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.*

object RawParquetWriter {
    @Throws(IOException::class)
    @JvmStatic
    fun main(args: Array<String>) {
        val schema = Types.buildMessage()
            .required(BINARY).`as`(LogicalTypeAnnotation.stringType()).named("id")
            .required(BINARY).`as`(LogicalTypeAnnotation.stringType()).named("birthDate")
            .required(BINARY).`as`(LogicalTypeAnnotation.stringType()).named("last_name")
            .required(BINARY).`as`(LogicalTypeAnnotation.stringType()).named("first_name")
            .named("Person")

        println(schema)

        val groupFactory = SimpleGroupFactory(schema)

        ExampleParquetWriter.builder(LocalOutputFile(Paths.get("outputfile.parquet")))
            .withType(schema)
            .withPageSize(ParquetProperties.DEFAULT_PAGE_SIZE)
            .build().use { writer ->
                writer.write(
                    groupFactory.newGroup()
                        .append("id", "dd82377f-e11d-49ea-8c96-cc1ae3ebec9d")
                        .append("birthDate", "1999-07-28T22:00:00Z")
                        .append("last_name", "Uthapa")
                        .append("first_name", "Robin")
                )
                writer.write(
                    groupFactory.newGroup()
                        .append("id", "d09922b1-d093-4b53-b982-7a58bfda55b9")
                        .append("birthDate", "1995-10-12T23:00:00Z")
                        .append("last_name", "park")
                        .append("first_name", "jimin")
                )
                writer.write(
                    groupFactory.newGroup()
                        .append("id", "cc4833ff-9bea-4a01-a27e-49da5993996c")
                        .append("birthDate", "1995-10-12T23:00:00Z")
                        .append("last_name", "park")
                        .append("first_name", "jimin")
                )
            }
        println("Parquet file written without Avro: people.parquet")
    }
}
