/**
 * ServiceRecordsTest.java
 */
package cz.vutbr.fit.layout.rdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.util.Values;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.junit.Test;

import cz.vutbr.fit.layout.api.ServiceConfig;
import cz.vutbr.fit.layout.ontology.FL;
import cz.vutbr.fit.layout.rdf.text.CompleteTextProvider;

/**
 * Tests for {@link ServiceRecords}.
 */
public class ServiceRecordsTest
{

    @Test
    public void recordIsWrittenReplacedAndLoaded()
    {
        RDFStorage storage = RDFStorage.createMemory(null);
        IRI tree = Values.iri("http://example.org/art2");
        CompleteTextProvider ct = new CompleteTextProvider(false, "%", false);
        assertNull(ServiceRecords.loadRecord(storage, tree, ct.getId()));

        ServiceRecords.replaceRecord(storage, tree, ct);
        ServiceConfig conf = ServiceRecords.loadRecord(storage, tree, ct.getId());
        assertEquals("FitLayout.CompleteText", conf.getServiceId());
        assertEquals(Boolean.FALSE, conf.getParams().get("layoutSpaces"));
        assertEquals("%", conf.getParams().get("separator"));

        ct.setLayoutSpaces(true);
        ServiceRecords.replaceRecord(storage, tree, ct);
        conf = ServiceRecords.loadRecord(storage, tree, ct.getId());
        assertEquals(Boolean.TRUE, conf.getParams().get("layoutSpaces"));
        assertEquals(3, conf.getParams().size());

        try (RepositoryConnection con = storage.getConnection()) {
            IRI rec = ServiceRecords.getRecordIri(tree, ct.getId());
            assertEquals(1, con.getStatements(tree, FL.processedWith, rec, false, tree).stream().count());
            assertEquals(1, con.getStatements(tree, FL.processedBy, null, false, tree).stream().count());
            assertEquals(1, con.getStatements(rec, FL.createdOn, null, false, tree).stream().count());
            assertEquals(3, con.getStatements(rec, FL.param, null, false, tree).stream().count());
            // a single value per parameter after the second run
            assertTrue(con.getStatements(null, FL.paramValue, null, false, tree).stream().count() == 3);
        }
        storage.close();
    }

}
