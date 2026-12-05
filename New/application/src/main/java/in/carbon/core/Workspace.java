package in.carbon.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Application state separated from the JavaFX scene graph. */
public final class Workspace {
    private final RecordStore store;
    private final List<Activity> activities = new ArrayList<>();
    private final Map<String, ActionDecision> actionDecisions = new HashMap<>();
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
        actionDecisions.clear();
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
        actionDecisions.remove(activity.id());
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
        if (activity == null || actionDecisions.containsKey(activity.id())) return Optional.empty();
        return ActionPlanner.suggestion(activity);
    }

    /** Record a decision only for the current, eligible plan of a saved record. */
    public void recordDecision(ActionPlan action, ActionDecision decision) {
        Objects.requireNonNull(action, "Action");
        Objects.requireNonNull(decision, "Decision");
        boolean eligible = activities.stream()
                .filter(activity -> activity.id().equals(action.activityId()))
                .flatMap(activity -> ActionPlanner.suggestion(activity).stream())
                .anyMatch(action::equals);
        if (!eligible) throw new IllegalArgumentException("Select an eligible plan for a saved activity");
        actionDecisions.put(action.activityId(), decision);
    }

    public Optional<ActionDecision> actionDecision(String activityId) {
        return Optional.ofNullable(actionDecisions.get(activityId));
    }

    public void choose(ActionPlan action) { recordDecision(action, ActionDecision.CHOSEN); }
    public void dismiss(ActionPlan action) { recordDecision(action, ActionDecision.NOT_FEASIBLE); }
    public boolean chosen(String id) { return actionDecisions.get(id) == ActionDecision.CHOSEN; }
    public boolean dismissed(String id) { return actionDecisions.get(id) == ActionDecision.NOT_FEASIBLE; }
}
