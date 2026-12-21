/**
 * ServiceRecords.java
 *
 * Created on 21. 12. 2026 by burgetr
 */
package cz.vutbr.fit.layout.rdf;

import java.util.Date;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Literal;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.util.Values;

import cz.vutbr.fit.layout.api.Parameter;
import cz.vutbr.fit.layout.api.ParametrizedOperation;
import cz.vutbr.fit.layout.api.Service;
import cz.vutbr.fit.layout.api.ServiceConfig;
import cz.vutbr.fit.layout.ontology.FL;

/**
 * Records of the services that post-processed an existing artifact (e.g. added text or relations
 * to an area tree). Besides the {@code fl:processedBy "<service id>"} statement, a record node
 * is created and linked by {@code fl:processedWith}:
 * <pre>
 * &lt;artifact&gt; fl:processedBy "FitLayout.CompleteText" ;
 *     fl:processedWith &lt;artifact-proc-FitLayout.CompleteText&gt; .
 * &lt;artifact-proc-FitLayout.CompleteText&gt; fl:service "FitLayout.CompleteText" ;
 *     fl:createdOn "..."^^xsd:dateTime ;
 *     fl:param &lt;artifact-proc-FitLayout.CompleteText-p-layoutSpaces&gt; , ... .
 * &lt;artifact-proc-FitLayout.CompleteText-p-layoutSpaces&gt; fl:paramName "layoutSpaces" ;
 *     fl:paramValue true .
 * </pre>
 * The record has the same form as a service configuration, so it can be read by
 * {@link RDFStorage#loadServiceConfig(IRI)}. There is one record per artifact and service;
 * a new run of the service replaces it.
 *
 * @author burgetr
 */
public class ServiceRecords
{

    private ServiceRecords()
    {
    }

    /**
     * Creates the IRI of the record of a service applied to an artifact.
     * @param artifactIri the artifact IRI
     * @param serviceId the service ID
     * @return the record IRI
     */
    public static IRI getRecordIri(IRI artifactIri, String serviceId)
    {
        return Values.iri(artifactIri.stringValue() + "-proc-" + serviceId);
    }

    /**
     * Adds the {@code fl:processedBy} statement and the processing record of a service
     * with its current parameter values to a model.
     * @param model the target model
     * @param artifactIri the processed artifact
     * @param service the service that processed the artifact
     */
    public static <S extends Service & ParametrizedOperation> void addRecord(Model model, IRI artifactIri, S service)
    {
        final String id = service.getId();
        final IRI rec = getRecordIri(artifactIri, id);
        model.add(artifactIri, FL.processedBy, Values.literal(id));
        model.add(artifactIri, FL.processedWith, rec);
        model.add(rec, FL.service, Values.literal(id));
        model.add(rec, FL.createdOn, Values.literal(new Date()));
        for (Parameter param : service.getParams())
        {
            final Object value = service.getParam(param.getName());
            if (value != null)
            {
                final IRI pnode = Values.iri(rec.stringValue() + "-p-" + param.getName());
                model.add(rec, FL.param, pnode);
                model.add(pnode, FL.paramName, Values.literal(param.getName()));
                model.add(pnode, FL.paramValue, toLiteral(value));
            }
        }
    }

    /**
     * Creates a SPARQL update that removes the record of a service from the artifact context
     * (to be executed before a new record is inserted). The {@code fl:processedBy} statement is kept.
     * @param artifactIri the artifact IRI (also the context IRI)
     * @param serviceId the service ID
     * @return the SPARQL update string
     */
    public static String getRemoveQuery(IRI artifactIri, String serviceId)
    {
        final String a = "<" + artifactIri.stringValue() + ">";
        final String r = "<" + getRecordIri(artifactIri, serviceId).stringValue() + ">";
        final String param = "<" + FL.param.stringValue() + ">";
        return "DELETE { GRAPH " + a + " { " + a + " <" + FL.processedWith.stringValue() + "> " + r + " . "
                + r + " ?p ?o . ?pn ?pp ?po } } "
                + "WHERE { GRAPH " + a + " { " + r + " ?p ?o . "
                + "OPTIONAL { " + r + " " + param + " ?pn . ?pn ?pp ?po } } }";
    }

    /**
     * Removes the previous record of a service and stores the new one in the artifact context.
     * @param storage the RDF storage
     * @param artifactIri the processed artifact
     * @param service the service that processed the artifact
     */
    public static <S extends Service & ParametrizedOperation> void replaceRecord(RDFStorage storage, IRI artifactIri, S service)
    {
        storage.execSparqlUpdate(getRemoveQuery(artifactIri, service.getId()));
        final Model model = new org.eclipse.rdf4j.model.impl.DynamicModelFactory().createEmptyModel();
        addRecord(model, artifactIri, service);
        storage.insertGraph(model, artifactIri);
    }

    /**
     * Loads the record of a service applied to an artifact.
     * @param storage the RDF storage
     * @param artifactIri the artifact IRI
     * @param serviceId the service ID
     * @return the service configuration used or {@code null} when there is no record
     */
    public static ServiceConfig loadRecord(RDFStorage storage, IRI artifactIri, String serviceId)
    {
        return storage.loadServiceConfig(getRecordIri(artifactIri, serviceId));
    }

    private static Literal toLiteral(Object value)
    {
        if (value instanceof Boolean)
            return Values.literal((Boolean) value);
        else if (value instanceof Integer)
            return Values.literal((Integer) value);
        else if (value instanceof Long)
            return Values.literal((Long) value);
        else if (value instanceof Float)
            return Values.literal((Float) value);
        else if (value instanceof Double)
            return Values.literal((Double) value);
        else
            return Values.literal(value.toString());
    }

}
