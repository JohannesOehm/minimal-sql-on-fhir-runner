package de.unimuenster.imi.fhir.sqlonfhir2.storage

import ca.uhn.fhir.context.FhirContext
import com.google.gson.stream.JsonWriter
import org.hl7.fhir.r4.model.Base
import org.hl7.fhir.r4.utils.sql.*
import java.io.StringWriter
import java.io.Writer
import java.time.ZoneId
import java.time.format.DateTimeFormatter


/**
 * This uses the Gson streaming API for better performance compared to org.hl7.fhir.r4.utils.sql.StorageJson
 * Gson is already included in HAPI, so no extra dependency is needed.
 *
 * @param ndJson If set to true, a new-line delimited JSON file will be created instead of a single huge JSON array
 */
class GsonStreamingStorage(ctx: FhirContext, val ndJson: Boolean = false) : Storage {
    private val jsonParser = ctx.newJsonParser() // needed for json serialization of complex types


    class GsonStreamStore(name: String?) : Store(name) {
        val writer: Writer = StringWriter()
        var json = JsonWriter(writer)
    }

    override fun supportsArrays() = Validator.TrueFalseOrUnknown.TRUE

    override fun supportsComplexTypes() = Validator.TrueFalseOrUnknown.TRUE

    override fun createStore(name: String?, columns: List<Column?>): Store {
        return GsonStreamStore(name).apply {
            if(!ndJson) {
                json.beginArray()
            }
        }
    }

    override fun addRow(store: Store, cells: List<Cell>) {
        store as GsonStreamStore

        store.json.beginObject()
        for (cell in cells) {
            store.json.name(cell.column.name)

            if (cell.column.isColl) {
                store.json.beginArray()
            }

            for (value in cell.values) {
                when (cell.column.kind) {
                    ColumnKind.String -> store.json.value(value.valueString)
                    ColumnKind.DateTime -> store.json.value(DateTimeFormatter.ISO_INSTANT.format(value.valueDate.toInstant()))
                    ColumnKind.Integer -> store.json.value(value.valueInt)
                    ColumnKind.Decimal -> store.json.value(value.valueDecimal)
                    ColumnKind.Binary -> store.json.value(
                        java.util.Base64.getEncoder().encodeToString(value.valueBinary)
                    )

                    ColumnKind.Time -> store.json.value(value.valueDate.toLocalTime().toString())
                    ColumnKind.Boolean -> store.json.value(value.valueBoolean)
                    ColumnKind.Complex -> store.json.jsonValue(jsonParser.encodeToString(value.valueComplex))
                    ColumnKind.Null -> store.json.nullValue()
                }
            }

            if (!cell.column.isColl && cell.values.isEmpty()) {
                store.json.nullValue()
            }

            if (cell.column.isColl) {
                store.json.endArray()

            }
        }
        store.json.endObject()

        if(ndJson) {
            store.json.flush()
            store.writer.write("\n")
            store.json = JsonWriter(store.writer)
        }

    }

    override fun finish(store: Store) {
        store as GsonStreamStore
        if(!ndJson) {
            store.json.endArray()
        }
        println(store.writer.toString())
    }

    override fun needsName() = Validator.TrueFalseOrUnknown.FALSE

    override fun getKeyForSourceResource(res: Base) = "${res.fhirType()}/${res.idBase}"

    override fun getKeyForTargetResource(res: Base) = "${res.fhirType()}/${res.idBase}"
}


fun java.util.Date.toLocalTime() = this.toInstant().atZone(ZoneId.systemDefault()).toLocalTime()