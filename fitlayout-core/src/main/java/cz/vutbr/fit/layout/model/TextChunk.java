/**
 * TextChunkArea.java
 *
 * Created on 26. 6. 2018, 13:52:54 by burgetr
 */
package cz.vutbr.fit.layout.model;

import java.util.List;

/**
 * An rectangular area representing a text chunk. The text of the chunk is not given by boxes;
 * it is specified explicitly.
 * 
 * @author burgetr
 */
public interface TextChunk extends ContentRect, Taggable
{
    
    /**
     * Gets the chunk set the chunk belongs to.
     * @return the chunk set or {@code null} when the chunk does not belong to any set.
     */
    public ChunkSet getChunkSet();
    
    /**
     * Gets the complete text of the chunk.
     * @return the text chunk.
     */
    public String getText();

    /**
     * Gets a readable name of the chunk for listing purposes.
     * @return the chunk name.
     */
    public String getName();
    
    /**
     * Sets a readable name of the chunk for listing purposes.
     * @param name the chunk name
     */
    public void setName(String name);
    
    /**
     * Gets the source area the chunk was extracted from.
     * @return the source area
     */
    public Area getSourceArea();

    /**
     * Gets all the source areas the chunk was extracted from, in their order (e.g. the lines
     * of a wrapped text). The first one is the {@link #getSourceArea()}.
     * @return the list of source areas; a single source area by default, an empty list when
     * there is no source area.
     */
    public default List<Area> getSourceAreas()
    {
        final Area a = getSourceArea();
        return (a == null) ? List.of() : List.of(a);
    }

    /**
     * Gets the source box the chunk was extracted from.
     * @return the source box
     */
    public Box getSourceBox();

    /**
     * Gets the font family of the chunk.
     * @return the font family name
     */
    public String getFontFamily();
    
    /**
     * Gets the text color of the chunk.
     * @return the text color
     */
    public Color getColor();
    
    /**
     * Gets the efficient background color of the chunk.
     * @return the background color or {@code nul} when transparent.
     */
    public Color getEffectiveBackgroundColor();
}
