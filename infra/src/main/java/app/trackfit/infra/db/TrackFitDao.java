package app.trackfit.infra.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

@Dao
public interface TrackFitDao {
    @Query("SELECT * FROM program ORDER BY name COLLATE NOCASE, id")
    List<Rows.ProgramRow> programs();

    @Query("SELECT * FROM program WHERE id = :id")
    Rows.ProgramRow program(String id);

    @Query("SELECT * FROM program_day WHERE program_id = :id ORDER BY position")
    List<Rows.DayRow> days(String id);

    @Query("SELECT * FROM exercise WHERE day_id = :id ORDER BY position")
    List<Rows.ExerciseRow> exercises(String id);

    @Upsert void saveProgram(Rows.ProgramRow program);

    @Query("DELETE FROM program WHERE id = :id")
    void deleteProgram(String id);

    @Query("DELETE FROM program_day WHERE program_id = :id")
    void clearDays(String id);

    @Insert void insertDay(Rows.DayRow day);
    @Insert void insertExercises(List<Rows.ExerciseRow> exercises);

    @Query("SELECT * FROM training_state WHERE id = 1")
    Rows.TrainingRow training();

    @Upsert void saveTraining(Rows.TrainingRow state);

    @Query("SELECT * FROM report ORDER BY position")
    List<Rows.ReportRow> reports();

    @Query("DELETE FROM report")
    void clearReports();

    @Insert void insertReports(List<Rows.ReportRow> reports);
    @Insert(onConflict = OnConflictStrategy.ABORT) void insertLog(List<Rows.LogRow> log);

    @Query("SELECT * FROM workout_log ORDER BY closed_at, id")
    List<Rows.LogRow> log();

    @Query("SELECT * FROM profile WHERE id = 1")
    Rows.ProfileRow profile();

    @Upsert void saveProfile(Rows.ProfileRow profile);

    @Query("SELECT * FROM personal_record ORDER BY date DESC, id")
    List<Rows.RecordRow> records();

    @Query("SELECT * FROM personal_record WHERE id = :id")
    Rows.RecordRow record(String id);

    @Query("SELECT * FROM record_param WHERE record_id = :id ORDER BY position")
    List<Rows.ParameterRow> recordParameters(String id);

    @Upsert void saveRecord(Rows.RecordRow record);

    @Query("DELETE FROM record_param WHERE record_id = :id")
    void clearRecordParameters(String id);

    @Insert void insertRecordParameters(List<Rows.ParameterRow> parameters);

    @Query("DELETE FROM personal_record WHERE id = :id")
    void deleteRecord(String id);

    @Query("SELECT * FROM coach_memory WHERE id = 1")
    Rows.CoachMemoryRow coachMemory();

    @Upsert void saveCoachMemory(Rows.CoachMemoryRow memory);

    @Query("SELECT COUNT(*) FROM workout_log WHERE date = :date AND result = 'COMPLETED'")
    int fullCompletionsOn(String date);
}
