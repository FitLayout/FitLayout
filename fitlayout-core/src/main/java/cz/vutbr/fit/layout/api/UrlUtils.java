/**
 * UrlUtils.java
 *
 * Created on 29. 11. 2026 by burgetr
 */
package cz.vutbr.fit.layout.api;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;

/**
 * URL creation utilities that replace the deprecated {@code java.net.URL} constructors.
 *
 * @author burgetr
 */
public class UrlUtils
{

    private UrlUtils()
    {
    }

    /**
     * Creates a URL from a string. This is a replacement of the deprecated {@code new URL(String)}
     * constructor. The string is parsed as a URI first. When it contains characters that are not
     * allowed in a URI (e.g. spaces in file paths), they are quoted so that the strings accepted by
     * the original constructor are still accepted.
     *
     * @param spec the URL string
     * @return the created URL
     * @throws MalformedURLException when the string is not a valid absolute URL
     */
    public static URL toURL(String spec) throws MalformedURLException
    {
        if (spec == null)
            throw new MalformedURLException("null URL");
        try
        {
            URI uri;
            try
            {
                uri = new URI(spec);
            }
            catch (URISyntaxException e)
            {
                uri = quotedURI(spec, e);
            }
            return uri.toURL();
        }
        catch (URISyntaxException | IllegalArgumentException e)
        {
            MalformedURLException ex = new MalformedURLException(e.getMessage());
            ex.initCause(e);
            throw ex;
        }
    }

    /**
     * Creates a URL from a string that is known to be valid (e.g. a constant).
     *
     * @param spec the URL string
     * @return the created URL
     * @throws IllegalArgumentException when the string is not a valid absolute URL
     */
    public static URL createURL(String spec)
    {
        try
        {
            return toURL(spec);
        }
        catch (MalformedURLException e)
        {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /**
     * Creates a URI using the multi-argument constructor that quotes the illegal characters.
     */
    private static URI quotedURI(String spec, URISyntaxException original) throws URISyntaxException
    {
        final int colon = spec.indexOf(':');
        if (colon <= 0)
            throw original;
        final String scheme = spec.substring(0, colon);
        String ssp = spec.substring(colon + 1);
        String fragment = null;
        final int hash = ssp.indexOf('#');
        if (hash >= 0)
        {
            fragment = ssp.substring(hash + 1);
            ssp = ssp.substring(0, hash);
        }
        return new URI(scheme, ssp, fragment);
    }

}
