package de.unimuenster.imi.fhir.sqlonfhir2.storage

import ca.uhn.fhir.context.FhirContext
import com.google.gson.stream.JsonWriter
import org.apache.parquet.column.ParquetProperties
import org.apache.parquet.example.data.simple.SimpleGroupFactory
import org.apache.parquet.hadoop.example.ExampleParquetWriter
import org.apache.parquet.io.LocalOutputFile
import org.apache.parquet.schema.LogicalTypeAnnotation
import org.apache.parquet.schema.MessageType
import org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.BINARY
import org.apache.parquet.schema.Type
import org.apache.parquet.schema.Types
import org.hl7.fhir.r4.model.Base
import org.hl7.fhir.r4.model.PrimitiveType
import org.hl7.fhir.r4.utils.sql.*
import java.io.StringWriter
import java.io.Writer
import java.nio.file.Paths
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Date
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists


/**
 *
 */
class ParquetStorage(ctx: FhirContext) : Storage {
    private val jsonParser = ctx.newJsonParser() // needed for json serialization of complex types


    class ParquetStore(name: String?, schema: MessageType) : Store(name) {
        val file = Paths.get("${name ?: "output"}.parquet").also { it.deleteIfExists() }

        val writer = ExampleParquetWriter.builder(LocalOutputFile(file))
            .withType(schema)
            .withPageSize(ParquetProperties.DEFAULT_PAGE_SIZE)
            .build()
        val groupFactory = SimpleGroupFactory(schema)
    }

    override fun supportsArrays() = Validator.TrueFalseOrUnknown.TRUE

    override fun supportsComplexTypes() = Validator.TrueFalseOrUnknown.TRUE

    override fun createStore(name: String?, columns: List<Column>): Store {
        var result: Types.GroupBuilder<MessageType> = Types.buildMessage()
        for (column in columns) {
            if(column.isColl)
                result.repeated(columnKindToBinaryType(column))
            else result.optional(columnKindToBinaryType(column))
                .`as`(columnKindToLogicalType(column))
                .named(column.name)
        }


        val schema = result.named("SqlOnFhirResult")

        return ParquetStore(name, schema)
    }

    private fun columnKindToBinaryType(column: Column): org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName = when (column.kind) { // or column.type
        ColumnKind.String -> BINARY
        ColumnKind.DateTime -> org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.INT64
        ColumnKind.Integer -> org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.INT64
        ColumnKind.Decimal ->  org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.INT64 //TODO: : for 1 <= precision <= 18; precision < 10 will produce a warning
        ColumnKind.Binary -> BINARY //TODO?
        ColumnKind.Time -> org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.INT32
        ColumnKind.Boolean -> org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName.BOOLEAN
        ColumnKind.Complex -> BINARY
        else -> BINARY
    }


    private fun columnKindToLogicalType(column: Column): LogicalTypeAnnotation? = when (column.kind) { // or column.type
        ColumnKind.String -> LogicalTypeAnnotation.stringType()
        ColumnKind.DateTime -> LogicalTypeAnnotation.timestampType(false, LogicalTypeAnnotation.TimeUnit.MILLIS)
        ColumnKind.Integer -> LogicalTypeAnnotation.intType(64, true)
        ColumnKind.Decimal -> LogicalTypeAnnotation.decimalType(10, 10)
        ColumnKind.Binary -> LogicalTypeAnnotation.intType(8, false) //TODO?
        ColumnKind.Time -> LogicalTypeAnnotation.timeType(true, LogicalTypeAnnotation.TimeUnit.MILLIS)
        ColumnKind.Boolean -> LogicalTypeAnnotation.intType(1, false) // TODO
        ColumnKind.Complex -> LogicalTypeAnnotation.bsonType()
        else -> LogicalTypeAnnotation.stringType()
    }

    override fun addRow(store: Store, cells: List<Cell>) {
        store as ParquetStore
        val newObj = store.groupFactory.newGroup()
        for (cell in cells) {
            for (value in cell.values) {
                println(cell.column.name+"="+value)

                when(cell.column.kind) {

                }
                newObj.append(cell.column.name, value.valueString) //TODO
            }
        }

        store.writer.write(newObj)


    }

    override fun finish(store: Store) {
        store as ParquetStore
        store.writer.close()
    }

    override fun needsName() = Validator.TrueFalseOrUnknown.FALSE

    override fun getKeyForSourceResource(res: Base) = "${res.fhirType()}/${res.idBase}"

    override fun getKeyForTargetResource(res: Base) = "${res.fhirType()}/${res.idBase}"
}


