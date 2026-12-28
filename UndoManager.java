import java.util.Stack;

public class UndoManager {
    private final Stack<Runnable> actions = new Stack<>();

    
    public void record(Runnable undoAction) {
        actions.push(undoAction);
    }

    public boolean undo() {
        if (actions.isEmpty()) return false;
        actions.pop().run();
        return true;
    }
}