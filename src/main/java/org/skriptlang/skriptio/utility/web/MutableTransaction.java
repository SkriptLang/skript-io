package org.skriptlang.skriptio.utility.web;

/**
 * A transaction whose content type and headers can be changed.
 */
public interface MutableTransaction extends Transaction {

    void setContentType(String type);

    void setHeader(String header, String value);

    void removeHeader(String header);

}
