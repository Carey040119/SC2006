package source_packages.entity;

public class User {
    private String userId;
    private String name;
    private String email;
    private String passwordHash;
    private String savedBuildings;
    private String savedTrails;
    private String savedBins;

    public User(String userId, String name, String email, String passwordHash, String savedBuildings, String savedTrails, String savedBins) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.savedBuildings = savedBuildings;
        this.savedTrails = savedTrails;
        this.savedBins = savedBins;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSavedBuildings() {
        return savedBuildings;
    }

    public String getSavedTrails() {
        return savedTrails;
    }

    public String getSavedBins() {
        return savedBins;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void addSavedBuilding(String buildingId) {
        if (this.savedBuildings.isEmpty()) {
            this.savedBuildings = buildingId;
        } else {
            this.savedBuildings += ";" + buildingId;
        }
    }

    public void addSavedTrail(String trailId) {
        if (this.savedTrails.isEmpty()) {
            this.savedTrails = trailId;
        } else {
            this.savedTrails += ";" + trailId;
        }
    }

    public void addSavedBin(String binId) {
        if (this.savedBins.isEmpty()) {
            this.savedBins = binId;
        } else {
            this.savedBins += ";" + binId;
        }
    }

    public void removeSavedBuilding(String buildingId) {
        String[] buildings = this.savedBuildings.split(";");
        StringBuilder updated = new StringBuilder();
        for (String b : buildings) {
            if (!b.equals(buildingId)) {
                if (updated.length() > 0) {
                    updated.append(";");
                }
                updated.append(b);
            }
        }
        this.savedBuildings = updated.toString();
    }

    public void removeSavedTrail(String trailId) {
        String[] trails = this.savedTrails.split(";");
        StringBuilder updated = new StringBuilder();
        for (String t : trails) {
            if (!t.equals(trailId)) {
                if (updated.length() > 0) {
                    updated.append(";");
                }
                updated.append(t);
            }
        }
        this.savedTrails = updated.toString();
    }

    public void removeSavedBin(String binId) {
        String[] bins = this.savedBins.split(";");
        StringBuilder updated = new StringBuilder();
        for (String b : bins) {
            if (!b.equals(binId)) {
                if (updated.length() > 0) {
                    updated.append(";");
                }
                updated.append(b);
            }
        }
        this.savedBins = updated.toString();
    }

    public boolean hasSavedBuilding(String buildingId) {
        String[] buildings = this.savedBuildings.split(";");
        for (String b : buildings) {
            if (b.equals(buildingId)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasSavedTrail(String trailId) {
        String[] trails = this.savedTrails.split(";");
        for (String t : trails) {
            if (t.equals(trailId)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasSavedBin(String binId) {
        String[] bins = this.savedBins.split(";");
        for (String b : bins) {
            if (b.equals(binId)) {
                return true;
            }
        }
        return false;
    }
}
