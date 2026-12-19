package system.controller;

import system.common.LogAspect;
import system.common.Result;
import system.entity.CampusResource;
import system.service.ResourceService;
import java.util.List;

public class ResourceController {
    private static final ResourceController INSTANCE = new ResourceController();
    private ResourceController() {}
    public static ResourceController getInstance() { return INSTANCE; }

    private final ResourceService resourceService = ResourceService.getInstance();

    public Result<Void> handleAddResource(String name, String type, String location, String desc) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(resourceService, "addResource", currentUser, name, type, location, desc);
    }

    public Result<List<CampusResource>> handleDisplayAllResources() {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(resourceService, "displayAllResources", currentUser);
    }

    public Result<List<CampusResource>> handleDisplayAvailableResources() {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(resourceService, "displayAvailableResources", currentUser);
    }

    public Result<Void> handleUpdateResource(String id, String newName, String newStatus) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(resourceService, "updateResource", currentUser, id, newName, newStatus);
    }

    public Result<Void> handleDeleteResource(String id) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(resourceService, "deleteResource", currentUser, id);
    }
}