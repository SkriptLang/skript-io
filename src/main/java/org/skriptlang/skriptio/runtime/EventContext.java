package org.skriptlang.skriptio.runtime;

import org.jetbrains.annotations.Nullable;
import org.skriptlang.skriptio.utility.file.FileController;
import org.skriptlang.skriptio.utility.web.IncomingResponse;
import org.skriptlang.skriptio.utility.web.OutgoingRequest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Holds the resource stacks for a single event.
 * Stacks let nested sections keep their own resource on top.
 */
public final class EventContext {

    private final Deque<FileController> files = new ArrayDeque<>();
    private final Deque<OutgoingRequest> outgoingRequests = new ArrayDeque<>();
    private final Deque<IncomingResponse> incomingResponses = new ArrayDeque<>();

    synchronized void pushFile(FileController controller) {
        files.push(controller);
    }

    synchronized @Nullable FileController peekFile() {
        return files.peek();
    }

    synchronized FileController popFile() {
        return files.pop();
    }

    synchronized void pushOutgoingRequest(OutgoingRequest request) {
        outgoingRequests.push(request);
    }

    synchronized @Nullable OutgoingRequest peekOutgoingRequest() {
        return outgoingRequests.peek();
    }

    synchronized OutgoingRequest popOutgoingRequest() {
        return outgoingRequests.pop();
    }

    synchronized void pushIncomingResponse(IncomingResponse response) {
        incomingResponses.push(response);
    }

    synchronized @Nullable IncomingResponse peekIncomingResponse() {
        return incomingResponses.peek();
    }

    synchronized IncomingResponse popIncomingResponse() {
        return incomingResponses.pop();
    }

    synchronized List<OutgoingRequest> drainOutgoingRequests() {
        List<OutgoingRequest> drained = new ArrayList<>(outgoingRequests);
        outgoingRequests.clear();
        return drained;
    }

    synchronized List<IncomingResponse> drainIncomingResponses() {
        List<IncomingResponse> drained = new ArrayList<>(incomingResponses);
        incomingResponses.clear();
        return drained;
    }

    synchronized boolean isEmpty() {
        return files.isEmpty() && outgoingRequests.isEmpty() && incomingResponses.isEmpty();
    }

    synchronized void clear() {
        files.clear();
        outgoingRequests.clear();
        incomingResponses.clear();
    }

}
