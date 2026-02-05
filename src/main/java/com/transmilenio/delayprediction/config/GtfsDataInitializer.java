package com.transmilenio.delayprediction.config;

import com.transmilenio.delayprediction.repository.StopTimeRepository;
import com.transmilenio.delayprediction.application.GtfsStaticIngestionUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.nio.file.Paths;

@Configuration
public class GtfsDataInitializer {
    private static final Logger logger = LoggerFactory.getLogger(GtfsDataInitializer.class);

    @Autowired
    private GtfsStaticIngestionUseCase ingestionService;

    @Autowired
    private StopTimeRepository stopTimeRepository;

    @Value("${gtfs.static.path:data/gtfs_static/transmilenio}")
    private String gtfsStaticPath;

    @Bean
    public CommandLineRunner initGtfsData() {
        return args -> {
            logger.info("Checking for existing GTFS static data");
            long stopTimeCount = stopTimeRepository.count();
            if (stopTimeCount > 0) {
                logger.info("Found {} StopTime records in database, skipping GTFS static data ingestion", stopTimeCount);
                return;
            }

            logger.info("Starting GTFS static data initialization");
            String path = Paths.get(gtfsStaticPath).toAbsolutePath().toString();
            File gtfsDir = new File(path);
            logger.info("Checking GTFS directory: {}", path);
            if (!gtfsDir.exists() || !gtfsDir.isDirectory()) {
                logger.warn("GTFS directory does not exist or is not a directory: {}", path);
                return;
            }
            File[] files = gtfsDir.listFiles();
            if (files == null || files.length == 0) {
                logger.warn("No files found in GTFS directory: {}", path);
                return;
            }
            logger.info("Found {} files in GTFS directory: {}", files.length, path);
            for (File file : files) {
                logger.info("File: {}, Size: {} bytes", file.getName(), file.length());
            }
            logger.info("Ingesting GTFS data from: {}", path);
                try {
                    ingestionService.ingest(path);
                    logger.info("Successfully ingested GTFS data from: {}", path);
                } catch (Exception e) {
                    logger.error("Failed to ingest GTFS data from {}: {}", path, e.getMessage(), e);
                }
            logger.info("GTFS static data initialization completed");
        };
    }
}
