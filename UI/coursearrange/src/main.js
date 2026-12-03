import { createApp } from 'vue';
import { createPinia } from 'pinia';
import ElementPlus from 'element-plus';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import 'element-plus/dist/index.css';
import App from './App.vue';
import router from './router';
import { useAppStore } from './stores/app';
import '@/styles/index.css';

const app = createApp(App);

app.use(createPinia());
app.use(router);
// 全局启用简体中文：确认/取消、分页、日期选择器等内置文案统一中文
app.use(ElementPlus, { locale: zhCn });

// 首屏把缓存主题落到 <html data-theme>，与 index.html 的内联脚本保持一致。
useAppStore().loadTheme();

app.mount('#app');
