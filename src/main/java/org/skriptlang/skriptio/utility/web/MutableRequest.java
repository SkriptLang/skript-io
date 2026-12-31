package org.skriptlang.skriptio.utility.web;

/**
 * A web request whose method can be changed.
 */
public interface MutableRequest extends Request, MutableTransaction {

    void setMethod(String method);

}
