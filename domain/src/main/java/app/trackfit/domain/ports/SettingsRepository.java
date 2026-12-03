package app.trackfit.domain.ports;

public interface SettingsRepository {
    boolean pushEnabled();
    void setPushEnabled(boolean enabled);
    boolean coachEnabled();
    void setCoachEnabled(boolean enabled);
    String selectedCoachId();
    void setSelectedCoachId(String id);
}
