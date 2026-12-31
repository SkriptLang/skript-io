package org.skriptlang.skriptio.utility.web;

/**
 * A web response whose status code can be changed.
 */
public interface MutableResponse extends Response, MutableTransaction {

    void setStatusCode(int status);

}
