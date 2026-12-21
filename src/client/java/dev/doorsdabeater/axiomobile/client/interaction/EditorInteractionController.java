package dev.doorsdabeater.axiomobile.client.interaction;
public final class EditorInteractionController {
    private static final EditorInteractionController INSTANCE = new EditorInteractionController();
    private final RaycastEngine raycast = new RaycastEngine();
    private EditorInteractionController() {}
    public static EditorInteractionController getInstance() { return INSTANCE; }
    public RaycastEngine raycastEngine() { return raycast; }
}
