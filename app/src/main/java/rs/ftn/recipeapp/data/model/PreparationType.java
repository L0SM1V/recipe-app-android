package rs.ftn.recipeapp.data.model;

public enum PreparationType {
    COOKING, BAKING, FRYING, STEWING, GRILLING, BREADING, STEAMING, NO_HEAT, OTHER;

    public boolean requiresDuration() {
        return this != NO_HEAT && this != OTHER;
    }
}