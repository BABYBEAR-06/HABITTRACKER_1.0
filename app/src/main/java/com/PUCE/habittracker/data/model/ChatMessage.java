// data/model/ChatMessage.java
package com.PUCE.habittracker.data.model;

/**
 * Representa un mensaje en el chat de apoyo emocional.
 * isFromUser distingue burbujas del usuario vs burbujas de la IA.
 */
public class ChatMessage {

    private final String  text;
    private final boolean isFromUser;
    private final boolean isTyping;   // true = burbuja "..." mientras la IA responde
    private final boolean isError;
    private final long    timestamp;

    public ChatMessage(String text, boolean isFromUser) {
        this(text, isFromUser, false, false);
    }

    public ChatMessage(
            String text,
            boolean isFromUser,
            boolean isTyping,
            boolean isError
    ) {
        this.text       = text;
        this.isFromUser = isFromUser;
        this.isTyping   = isTyping;
        this.isError    = isError;
        this.timestamp  = System.currentTimeMillis();
    }

    public String  getText()       { return text; }
    public boolean isFromUser()    { return isFromUser; }
    public boolean isTyping()      { return isTyping; }
    public boolean isError()       { return isError; }
    public long    getTimestamp()  { return timestamp; }
}