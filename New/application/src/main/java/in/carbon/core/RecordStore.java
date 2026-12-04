package in.carbon.core;

import java.io.IOException;
import java.util.List;

/** Loads or replaces the complete collection of local activity records. */
public interface RecordStore {
    List<Activity> load() throws IOException;

    void save(List<Activity> activities) throws IOException;
}
