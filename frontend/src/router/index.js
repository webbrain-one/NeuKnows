import { createRouter, createWebHistory } from 'vue-router';
import { useUserStore } from '@/store/user';
import { ElMessage } from 'element-plus';

// 引入布局组件
import AdminLayout from '@/components/layout/AdminLayout.vue';
import UserLayout from '@/components/layout/UserLayout.vue';
//路由的核心作用就是明确了每个页面的跳转逻辑，以及跳转的路径
//路由的匹配的原则就是先到先得，最上边的优先匹配，要求完全匹配上去并且符合登录逻辑之后才能跳转




/**
 * 定义路由规则
 * meta 字段说明:
 *   - requiresAuth: boolean, 是否需要登录才能访问
 *   - roles: string[], 允许访问的角色列表 (如 ['管理员', '学生'])
 *   - title: string, 页面标题，可用于面包屑或浏览器标签
 */
const routes = [
  // 1. 公开访问路由 (无需登录)
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '首页' }
  },
  {
    path: '/auth',
    redirect: '/auth/login',
    children: [
      {
        path: 'login',
        name: 'Login',
        //路由被匹配到时渲染哪个组件，动态导入，提升用户体验
        component: () => import('@/views/auth/Login.vue'),
        meta: { title: '用户登录' }
      },
      {
        path: 'register',
        name: 'Register',
        component: () => import('@/views/auth/Register.vue'),
        meta: { title: '用户注册' }
      },
      // 可选的忘记密码页面
      // {
      //   path: 'forgot-password',
      //   name: 'ForgotPassword',
      //   component: () => import('@/views/auth/ForgotPassword.vue'),
      //   meta: { title: '忘记密码' }
      // }
    ]
  },

  // 2. 通用用户路由 (需要登录)
  {
    path: '/user',
    component: UserLayout, // 使用学生/教师的通用布局
    meta: { requiresAuth: true },
    redirect: '/user/profile',
    children: [

      // START: 新增游客专属 dashboard 路由
      {
        path: 'welcome',
        name: 'GuestDashboard',
        component: () => import('@/views/common/GuestDashboard.vue'),
        meta: { title: '欢迎' }
      },

      {
        path: 'profile',
        name: 'ProfileSettings',
        component: () => import('@/views/common/ProfileSettings.vue'),
        meta: { title: '个人设置' }
      },
      {
        path: 'certification',
        name: 'IdentityVerification',
        component: () => import('@/views/common/IdentityVerification.vue'),
        meta: { title: '身份认证' }
      },
      {
        path: 'knowledge',
        name: 'PersonalKB',
        component: () => import('@/views/common/PersonalKB.vue'),
        meta: { title: '个人知识库' }
      },
    ]
  },

// 3. 学生专属路由
{
  path: '/student',
  component: UserLayout,
  meta: { requiresAuth: true, roles: ['学生'] },
  redirect: '/student/academic-qa',
  children: [
    {
      path: 'academic-qa',
      name: 'StudentAcademicQA',
      component: () => import('@/views/student/AcademicQA.vue'),
      meta: { title: '教务问答' }
    },
    {
      // --- 核心修改：添加可选的 sessionId 参数 ---
      path: 'photo-search/:sessionId?', 
      name: 'StudentPhotoSearch',
      component: () => import('@/views/student/PhotoSearch.vue'),
      meta: { title: '拍照搜题' }
    },
    {
      // --- 核心修改：添加可选的 sessionId 参数 ---
      path: 'resume/:sessionId?', 
      name: 'StudentResumeAnalyzer',
      component: () => import('@/views/student/ResumeAnalyzer.vue'),
      meta: { title: '简历分析' }
    }
  ]
},

  // 4. 教师专属路由 (需要登录且角色为'教师')
  {
    path: '/teacher',
    component: UserLayout,
    meta: { requiresAuth: true, roles: ['教师'] },
    redirect: '/teacher/assistant',
    children: [
      {
        path: 'assistant',
        name: 'TeacherAssistant',
        component: () => import('@/views/teacher/TeachingAssistant.vue'),
        meta: { title: '教学辅助' }
      }
    ]
  },

  // /src/router/index.js

  // ...
  // 5. 管理员专属路由
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true, roles: ['管理员'] },
    redirect: '/admin/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: '系统监控' }
      },
      {
        path: 'users',
        name: 'AdminUserManagement',
        component: () => import('@/views/admin/UserManagement.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'content',
        name: 'AdminContentManagement',
        component: () => import('@/views/admin/ContentManagement.vue'),
        meta: { title: '内容管理' }
      },
      // --- START: 新增管理员专属的个人知识库路由 ---
      {
        path: 'knowledge', // 新路径: /admin/knowledge
        name: 'AdminPersonalKB',
        // 复用同一个页面组件，非常高效！
        component: () => import('@/views/common/PersonalKB.vue'), 
        meta: { title: '个人知识库' }
      }
      // --- END: 新增结束 ---
    ]
  },
  // ...

  // 6. 404 Not Found 路由 (必须放在最后)
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面未找到' }
  }
];

// 创建路由实例
const router = createRouter({
  history: createWebHistory(), // 使用 History 模式
  routes, // 注入路由规则
});

// 全局前置导航守卫，检查是否需要登录，具体就是判断前面路由当中requireAuth里的值
router.beforeEach(async (to, from, next) => {
  // 设置页面标题
  if (to.meta.title) {
    document.title = `${to.meta.title} - 东大知道`;
  } else {
    document.title = '东大知道';
  }

  const userStore = useUserStore();

  // 访问需要认证的页面
  //
  if (to.meta.requiresAuth) {//相当于读取requireAuth的值
    // 检查用户是否已登录 (通过检查 token)
    if (userStore.isLoggedIn) {
      // 如果已登录，但没有用户信息 (例如，用户刷新了页面)
      if (!userStore.userInfo) {
        try {
          // 异步获取用户信息
          await userStore.fetchUserInfo();
        } catch (error) {
          // 如果获取失败 (例如 token 失效)，则清空本地状态并重定向到登录页
          ElMessage.error('用户信息获取失败，请重新登录');
          userStore.logout(); // logout 方法内部会处理跳转
          return; // 结束导航
        }
      }
      
      // 检查角色权限
      // 如果路由需要特定角色 (to.meta.roles 存在)
      if (to.meta.roles && !to.meta.roles.includes(userStore.userRole)) {
        // 如果当前用户角色不在允许的角色列表中
        ElMessage.error('您没有权限访问此页面');
        // 重定向到用户有权限访问的首页或一个无权限提示页
        next({ name: 'Home' });
      } else {
        // 权限验证通过，允许导航
        next();
      }
    } else {
      // 未登录，重定向到登录页
      ElMessage.warning('请先登录后访问');
      // 保存用户原本想去的页面路径，以便登录后跳转回来
      next({ name: 'Login', query: { redirect: to.fullPath } });
    }
  } else {
    // 访问无需认证的页面 (如登录页、注册页)，直接放行
    next();
  }
});

export default router;