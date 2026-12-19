package org.zamcan.zamlink;

import javax.net.ssl.SSLContext;

/** OS work is behind a small boundary. UI strings returned by an adapter are never rendered as HTML. */
public interface Platform {
    String name();
    String kind();
    String inputMode(); // desktop, keyboard or view
    SSLContext serverContext() throws Exception;
    void input(String event);
    void release();
    void capture(boolean enabled);
    default String info(){return "";}
    default String extra(String op, String arg){return "";}
    default void changed(){}
}
