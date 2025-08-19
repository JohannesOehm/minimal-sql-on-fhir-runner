package de.unimuenster.imi.fhir.sqlonfhir2.provider

import ca.uhn.fhir.context.FhirContext
import org.hl7.fhir.r4.model.Base
import org.hl7.fhir.r4.model.Bundle
import org.hl7.fhir.r4.model.Patient
import org.hl7.fhir.r4.utils.sql.Provider


private val PAGE_FETCH_LIMIT = 50
class FhirRestApiProvider(val ctx: FhirContext, val serverBase: String) : Provider {
    override fun fetch(resourceType: String): List<Base> {
        val client = ctx.newRestfulGenericClient(serverBase)

        //client.registerInterceptor(BasicAuthInterceptor("username", "password"))

        var bundle = client.search<Bundle>().forResource(resourceType).execute()

        val results = bundle.entry.map { it.resource as Patient }.toMutableList()

        var pageCnt = 1
        while(bundle.link.singleOrNull { it.relation == "next" } != null && pageCnt++ < PAGE_FETCH_LIMIT) {
            val url = bundle.link.single { it.relation == "next" }.url
            println("Loading bundle '$url' ")

            bundle = client.loadPage().byUrl(url).andReturnBundle(Bundle::class.java).execute()
            results += bundle.entry.map { it.resource as Patient }
        }

        return results
    }

    override fun resolveReference(
        rootResource: Base?,
        ref: String?,
        specifiedResourceType: String?
    ): Base? {
        println("resolveReference(rootResource = [${rootResource}], ref = \"${ref}\", specifiedResourceType = [${specifiedResourceType}])")
        TODO("Not yet implemented")
    }
}