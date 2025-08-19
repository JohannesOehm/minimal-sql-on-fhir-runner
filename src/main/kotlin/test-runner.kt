package de.unimuenster.imi.fhir.sqlonfhir2

import ca.uhn.fhir.context.FhirContext
import ca.uhn.fhir.context.support.DefaultProfileValidationSupport
import de.unimuenster.imi.fhir.sqlonfhir2.provider.FhirRestApiProvider
import de.unimuenster.imi.fhir.sqlonfhir2.storage.GsonStreamingStorage
import de.unimuenster.imi.fhir.sqlonfhir2.storage.ParquetStorage
import org.hl7.fhir.r4.hapi.ctx.HapiWorkerContext
import org.hl7.fhir.r4.utils.sql.Runner
import org.hl7.fhir.utilities.json.parser.JsonParser


val viewDefinition = """
    {
      "resource": "Patient",
      "select": [
        {
          "column": [
            {
              "name": "id",
              "path": "id",
              "type": "string"
            },
            {
              "name": "birthDate",
              "path": "birthDate",
              "type": "date"
            }
          ]
        },
        {
          "forEach": "name",
          "column": [
            {
              "name": "last_name",
              "path": "family",
              "type": "string"
            },
            {
              "name": "first_name",
              "path": "given.join(' ')",
              "type": "string"
            }
          ]
        }
      ]
    }
""".trimIndent()

fun main() {
    val ctx = FhirContext.forR4()
    val viewDefinition = JsonParser.parseObject(viewDefinition)

    val runner = Runner()
    runner.context = HapiWorkerContext(ctx, DefaultProfileValidationSupport(ctx))

    //runner.storage = GsonStreamingStorage(ctx, ndJson = true)
    runner.storage = ParquetStorage(ctx)
    runner.provider = FhirRestApiProvider(ctx, "https://server.fire.ly/r4/")
    runner.execute(viewDefinition)
}