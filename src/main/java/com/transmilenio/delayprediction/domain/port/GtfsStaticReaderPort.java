package com.transmilenio.delayprediction.domain.port;

import com.transmilenio.delayprediction.domain.model.GtfsStaticData;

public interface GtfsStaticReaderPort {
    GtfsStaticData read(String gtfsFolderPath) throws Exception;
}
