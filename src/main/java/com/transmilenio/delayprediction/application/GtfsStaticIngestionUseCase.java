package com.transmilenio.delayprediction.application;

public interface GtfsStaticIngestionUseCase {
    void ingest(String gtfsFolderPath) throws Exception;
}
