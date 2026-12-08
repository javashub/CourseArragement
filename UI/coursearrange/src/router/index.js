import { createRouter, createWebHashHistory } from 'vue-router';
import BasicLayout from '@/layouts/BasicLayout.vue';
import LoginView from '@/views/auth/LoginView.vue';
import DashboardView from '@/views/dashboard/DashboardView.vue';
import CoursePlanView from '@/views/course/CoursePlanView.vue';
import ScheduleView from '@/views/course/ScheduleView.vue';
import BaseDataView from '@/views/base/BaseDataView.vue';
import SystemGuideView from '@/views/system/SystemGuideView.vue';
import CampusView from '@/views/organization/CampusView.vue';
import CollegeView from '@/views/organization/CollegeView.vue';
import StageView from '@/views/organization/StageView.vue';
import RegionView from '@/views/organization/RegionView.vue';
import AcademicCalendarView from '@/views/organization/AcademicCalendarView.vue';
import SystemConfigView from '@/views/system/SystemConfigView.vue';
import RbacManageView from '@/views/system/RbacManageView.vue';
import TeacherDashboardView from '@/views/teacher/TeacherDashboardView.vue';
import TeacherTimetableView from '@/views/teacher/TeacherTimetableView.vue';
import StudentDashboardView from '@/views/student/StudentDashboardView.vue';
import StudentTimetableView from '@/views/student/StudentTimetableView.vue';
import ProfileView from '@/views/account/ProfileView.vue';
import { useAuthStore } from '@/stores/auth';
import { resolveAccessRedirect } from './accessGuard';

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: LoginView,
    meta: {
      public: true,
      title: '登录'
    }
  },
  {
    path: '/',
    component: BasicLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: DashboardView,
        meta: {
          title: '工作台',
          permission: 'page:dashboard:view'
        }
      },
      {
        path: 'course-plan',
        name: 'CoursePlan',
        component: CoursePlanView,
        meta: {
          title: '排课任务',
          permission: 'page:course-plan:view'
        }
      },
      {
        path: 'schedule',
        name: 'Schedule',
        component: ScheduleView,
        meta: {
          title: '课表管理',
          permission: 'page:schedule:view'
        }
      },
      {
        path: 'base-data',
        redirect: '/base-data/teachers',
        meta: {
          title: '基础数据'
        }
      },
      {
        path: 'base-data/teachers',
        name: 'TeacherManagePage',
        component: BaseDataView,
        meta: {
          title: '教师管理',
          permission: 'page:teacher:view',
          resourceTab: 'teacher'
        }
      },
      {
        path: 'base-data/students',
        name: 'StudentManagePage',
        component: BaseDataView,
        meta: {
          title: '学生管理',
          permission: 'page:student:view',
          resourceTab: 'student'
        }
      },
      {
        path: 'base-data/courses',
        name: 'CourseManagePage',
        component: BaseDataView,
        meta: {
          title: '课程管理',
          permission: 'page:course:view',
          resourceTab: 'course'
        }
      },
      {
        path: 'base-data/teacher-courses',
        name: 'TeacherCoursePage',
        component: () => import('@/views/base/TeacherCourseView.vue'),
        meta: {
          title: '授课关系',
          permission: 'page:teacher-course:view'
        }
      },
      {
        path: 'base-data/buildings',
        name: 'BuildingPage',
        component: () => import('@/views/base/BuildingView.vue'),
        meta: {
          title: '教学楼',
          permission: 'page:building:view'
        }
      },
      {
        path: 'base-data/classrooms',
        name: 'ClassroomManagePage',
        component: BaseDataView,
        meta: {
          title: '教室管理',
          permission: 'page:classroom:view',
          resourceTab: 'classroom'
        }
      },
      {
        path: 'organization/campus',
        name: 'CampusPage',
        component: CampusView,
        meta: {
          title: '校区管理',
          permission: 'page:campus:view'
        }
      },
      {
        path: 'organization/college',
        name: 'CollegePage',
        component: CollegeView,
        meta: {
          title: '学院管理',
          permission: 'page:college:view'
        }
      },
      {
        path: 'organization/stage',
        name: 'StagePage',
        component: StageView,
        meta: {
          title: '学段管理',
          permission: 'page:stage:view'
        }
      },
      {
        path: 'organization/academic-calendar',
        name: 'AcademicCalendarPage',
        component: AcademicCalendarView,
        meta: {
          title: '学年学期',
          permission: 'page:academic-calendar:view'
        }
      },
      {
        path: 'organization/region',
        name: 'RegionPage',
        component: RegionView,
        meta: {
          title: '行政区划',
          permission: 'page:region:view'
        }
      },
      {
        path: 'system/config',
        name: 'SystemConfigPage',
        component: SystemConfigView,
        meta: {
          title: '系统配置',
          permission: 'page:config:view'
        }
      },
      {
        path: 'system/rbac',
        name: 'RbacManagePage',
        component: RbacManageView,
        meta: {
          title: '权限管理',
          permission: 'page:rbac:view'
        }
      },
      {
        path: 'teacher/dashboard',
        name: 'TeacherDashboard',
        component: TeacherDashboardView,
        meta: {
          title: '教师工作台',
          permission: 'page:teacher-home:view'
        }
      },
      {
        path: 'teacher/timetable',
        name: 'TeacherTimetable',
        component: TeacherTimetableView,
        meta: {
          title: '我的课表',
          permission: 'page:teacher-timetable:view'
        }
      },
      {
        path: 'student/dashboard',
        name: 'StudentDashboard',
        component: StudentDashboardView,
        meta: {
          title: '学生工作台',
          permission: 'page:student-home:view'
        }
      },
      {
        path: 'student/timetable',
        name: 'StudentTimetable',
        component: StudentTimetableView,
        meta: {
          title: '我的课表',
          permission: 'page:student-timetable:view'
        }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: ProfileView,
        meta: {
          title: '个人中心'
        }
      },
      {
        path: 'guide',
        name: 'Guide',
        component: SystemGuideView,
        meta: {
          title: '重构说明'
        }
      }
    ]
  }
];

const router = createRouter({
  history: createWebHashHistory(),
  routes
});

router.beforeEach((to) => {
  document.title = `${to.meta?.title || '页面'} - ${import.meta.env.VITE_APP_TITLE || '课程排课系统'}`;
  const authStore = useAuthStore();
  if (to.meta?.public) {
    return true;
  }
  if (!authStore.isLoggedIn) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    };
  }
  if (!authStore.contextLoaded) {
    return authStore
      .loadAuthContext()
      .then(() => {
        const redirectPath = resolveAccessRedirect({
          permission: to.meta?.permission,
          hasPermission: authStore.hasPermission(to.meta?.permission),
          firstAccessiblePath: authStore.firstAccessiblePath,
          targetPath: to.path
        });
        if (redirectPath) {
          return redirectPath;
        }
        if (to.path === '/' && authStore.firstAccessiblePath) {
          return authStore.firstAccessiblePath;
        }
        return true;
      })
      .catch(() => {
        authStore.clearLoginState();
        return {
          path: '/login',
          query: {
            redirect: to.fullPath
          }
        };
      });
  }
  const redirectPath = resolveAccessRedirect({
    permission: to.meta?.permission,
    hasPermission: authStore.hasPermission(to.meta?.permission),
    firstAccessiblePath: authStore.firstAccessiblePath,
    targetPath: to.path
  });
  if (redirectPath) {
    return redirectPath;
  }
  return true;
});

export default router;
