package system.controller;

import system.common.LogAspect;
import system.common.Result;
import system.entity.User;
import system.service.UserService;

public class UserController {
    private static final UserController INSTANCE = new UserController();
    private UserController() {}
    public static UserController getInstance() { return INSTANCE; }

    private final UserService userService = UserService.getInstance();

    public Result<User> handleLogin(String username, String password) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(userService, "executeLogin", currentUser, username, password);
    }

    public Result<Void> handleRegister(String username, String password, String role) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(userService, "executeRegister", currentUser, username, password, role);
    }
}