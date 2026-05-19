package meetings.template.entity;

/**
 * Enumeration representing the position of the logo in the meeting minutes
 * template.
 * 
 * <p>
 * This enum defines 6 possible positions for the logo:
 * <ul>
 * <li>Top positions: LEFT, CENTER, RIGHT</li>
 * <li>Bottom positions: LEFT, CENTER, RIGHT</li>
 * </ul>
 * 
 * <p>
 * The logo position is used to determine where the company logo should be
 * displayed
 * in the generated meeting minutes document.
 */
public enum LogoPosition {
    /**
     * Logo positioned at the top-left corner of the document.
     */
    TOP_LEFT,

    /**
     * Logo positioned at the top-center of the document.
     */
    TOP_CENTER,

    /**
     * Logo positioned at the top-right corner of the document.
     */
    TOP_RIGHT,

    /**
     * Logo positioned at the bottom-left corner of the document.
     */
    BOTTOM_LEFT,

    /**
     * Logo positioned at the bottom-center of the document.
     */
    BOTTOM_CENTER,

    /**
     * Logo positioned at the bottom-right corner of the document.
     */
    BOTTOM_RIGHT
}
