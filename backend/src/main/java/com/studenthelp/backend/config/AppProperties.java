package com.studenthelp.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();
    private RateLimit rateLimit = new RateLimit();
    private Seed seed = new Seed();

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public Storage getStorage() {
        return storage;
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    public Seed getSeed() {
        return seed;
    }

    public void setSeed(Seed seed) {
        this.seed = seed;
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:3000", "http://localhost:5173");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Jwt {
        private String secret = "dev-only-change-this-32-byte-minimum-secret-key-2026!";
        private long accessExpirationSeconds = 900;
        private long refreshExpirationSeconds = 604800;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getAccessExpirationSeconds() {
            return accessExpirationSeconds;
        }

        public void setAccessExpirationSeconds(long accessExpirationSeconds) {
            this.accessExpirationSeconds = accessExpirationSeconds;
        }

        public long getRefreshExpirationSeconds() {
            return refreshExpirationSeconds;
        }

        public void setRefreshExpirationSeconds(long refreshExpirationSeconds) {
            this.refreshExpirationSeconds = refreshExpirationSeconds;
        }
    }

    public static class Storage {
        private String resumeDir = "./storage/resumes";

        public String getResumeDir() {
            return resumeDir;
        }

        public void setResumeDir(String resumeDir) {
            this.resumeDir = resumeDir;
        }
    }

    public static class RateLimit {
        private int authMaxRequests = 60;
        private int windowSeconds = 60;

        public int getAuthMaxRequests() {
            return authMaxRequests;
        }

        public void setAuthMaxRequests(int authMaxRequests) {
            this.authMaxRequests = authMaxRequests;
        }

        public int getWindowSeconds() {
            return windowSeconds;
        }

        public void setWindowSeconds(int windowSeconds) {
            this.windowSeconds = windowSeconds;
        }
    }

    public static class Seed {
        private boolean demoData = true;

        public boolean isDemoData() {
            return demoData;
        }

        public void setDemoData(boolean demoData) {
            this.demoData = demoData;
        }
    }
}
