/**
 * AddValueTest.java
 */
package cz.vutbr.fit.layout.rdf.test;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.math.BigInteger;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Literal;
import org.eclipse.rdf4j.model.ValueFactory;
import org.eclipse.rdf4j.model.vocabulary.XSD;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import cz.vutbr.fit.layout.rdf.RDFStorage;

/**
 * Literal datatypes created by RDFStorage.addValue() for Java values, including the BigDecimal values
 * that JSON-B produces for JSON numbers (the REST /repository/add endpoint).
 */
public class AddValueTest
{
    private RDFStorage storage;
    private ValueFactory vf;
    private IRI subj, ctx;
    private int n = 0;

    @Before
    public void setUp()
    {
        storage = RDFStorage.createMemory(null);
        vf = storage.getValueFactory();
        subj = vf.createIRI("http://example.org/s");
        ctx = vf.createIRI("http://example.org/ctx");
    }

    @After
    public void tearDown()
    {
        storage.close();
    }

    private Literal add(Object value)
    {
        final IRI pred = vf.createIRI("http://example.org/p" + (n++));
        storage.addValue(subj, pred, value, ctx);
        return (Literal) storage.getPropertyValue(subj, pred);
    }

    @Test
    public void primitiveWrappers()
    {
        assertEquals(XSD.INT, add(5).getDatatype());
        assertEquals(XSD.LONG, add(5L).getDatatype());
        assertEquals(XSD.FLOAT, add(0.5f).getDatatype());
        assertEquals(XSD.DOUBLE, add(0.5).getDatatype());
        assertEquals(XSD.BOOLEAN, add(true).getDatatype());
        assertEquals(XSD.STRING, add("abc").getDatatype());
    }

    @Test
    public void jsonNumbers()
    {
        final Literal frac = add(new BigDecimal("0.75"));
        assertEquals(XSD.DOUBLE, frac.getDatatype());
        assertEquals(0.75, frac.doubleValue(), 0.0);
        assertEquals(XSD.DOUBLE, add(new BigDecimal("1.0")).getDatatype()); // a float sent by a client
        final Literal one = add(new BigDecimal("1"));
        assertEquals(XSD.INT, one.getDatatype());
        assertEquals(1, one.intValue());
        assertEquals(XSD.INT, add(new BigDecimal("1E+2")).getDatatype());
        assertEquals(XSD.LONG, add(new BigDecimal("10000000000")).getDatatype());
        assertEquals(XSD.INTEGER, add(new BigDecimal("100000000000000000000")).getDatatype());
        assertEquals(XSD.INTEGER, add(new BigInteger("100000000000000000000")).getDatatype());
        assertEquals(XSD.INT, add((short) 3).getDatatype());
    }
}
