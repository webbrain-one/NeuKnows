package com.neuknows.common.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.neuknows.common.entity.Role;
import com.neuknows.common.repository.RoleRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    @Override
    public void run(String... args) throws Exception {
        // 项目启动时，检查并创建基础角色
        createRoleIfNotFound("ROLE_ADMIN", "管理员");
        createRoleIfNotFound("ROLE_TEACHER", "教师");
        createRoleIfNotFound("ROLE_STUDENT", "学生");
        createRoleIfNotFound("ROLE_VISITOR", "游客");
    }

    private void createRoleIfNotFound(String roleName, String roleDesc) {
        if (!roleRepository.findByRoleName(roleName).isPresent()) {
            Role role = Role.builder()
                    .roleName(roleName)
                    .roleDesc(roleDesc)
                    .build();
            roleRepository.save(role);
            System.out.println("Created role: " + roleName);
        }
    }
}