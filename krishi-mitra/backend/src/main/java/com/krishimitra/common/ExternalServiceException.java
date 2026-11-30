package com.krishimitra.common;

/** An upstream provider (Sarvam, Claude, Open-Meteo, AGMARKNET...) failed. Message is safe to show users. */
public class ExternalServiceException extends RuntimeException {
    private final String service;
    public ExternalServiceException(String service, String message) { super(message); this.service = service; }
    public String getService() { return service; }
}
