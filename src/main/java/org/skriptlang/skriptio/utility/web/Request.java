package org.skriptlang.skriptio.utility.web;

import java.net.URI;

public interface Request extends Transaction {

    URI getPath();

    String getSource();

}
