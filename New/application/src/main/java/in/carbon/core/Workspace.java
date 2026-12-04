package in.carbon.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Application state separated from the JavaFX scene graph. */
public final class Workspace {
    private final RecordStore store;
    private final List<Activity> activities = new ArrayList<>();
    private final Set<String> chosenActions = new HashSet<>();
    private final Set<String> dismissedActions = new HashSet<>();
    private boolean loadFailed;

    public Workspace(Path storePath) {
        this(new LocalStore(storePath));
    }

    public Workspace(RecordStore store) {
        this.store = Objects.requireNonNull(store, "Record store");
    }

    public Path path() {
        if (store instanceof LocalStore localStore) {
            return localStore.path();
        }
        throw new IllegalStateException("This record store has no local file path");
    }

    public List<Activity> activities() { return Collections.unmodifiableList(activities); }

    /** Find the most recently saved quantity in the already selected category and scope. */
    public Optional<EntryPreset> recentPreset(Category category, Scope scope) {
        return activities.reversed().stream()
                .filter(activity -> activity.category() == category && activity.scope() == scope)
                .findFirst()
                .map(activity -> new EntryPreset(activity.category(), activity.quantity()));
    }

    public void load() throws IOException {
        List<Activity> loaded;
        try {
            loaded = store.load();
        } catch (IOException e) {
            loadFailed = true;
            throw e;
        }
        activities.clear();
        activities.addAll(loaded);
        chosenActions.clear();
        dismissedActions.clear();
        loadFailed = false;
    }

    public void add(Activity activity) throws IOException {
        List<Activity> updated = new ArrayList<>(activities);
        updated.add(activity);
        commit(updated);
    }

    public void delete(Activity activity) throws IOException {
        List<Activity> updated = new ArrayList<>(activities);
        if (!updated.remove(activity)) return;
        commit(updated);
        chosenActions.remove(activity.id());
        dismissedActions.remove(activity.id());
    }

    private void commit(List<Activity> updated) throws IOException {
        if (loadFailed) {
            throw new IOException("Reload the record store successfully before making changes");
        }
        CarbonService.validateCollection(updated);
        store.save(List.copyOf(updated));
        activities.clear();
        activities.addAll(updated);
    }

    public Optional<ActionPlan> suggestion(Activity activity) {
        if (activity == null || chosenActions.contains(activity.id()) || dismissedActions.contains(activity.id())) return Optional.empty();
        return ActionPlanner.suggestion(activity);
    }

    public void choose(ActionPlan action) { dismissedActions.remove(action.activityId()); chosenActions.add(action.activityId()); }
    public void dismiss(ActionPlan action) { chosenActions.remove(action.activityId()); dismissedActions.add(action.activityId()); }
    public boolean chosen(String id) { return chosenActions.contains(id); }
    public boolean dismissed(String id) { return dismissedActions.contains(id); }
}
