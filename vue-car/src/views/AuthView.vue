<template>
  <AuthLayout>
    <LoginForm v-if="activeTab === 'login'" @switch-to-register="switchToRegister" />
    <RegisterForm v-else @switch-to-login="switchToLogin" />
  </AuthLayout>
</template>

<script lang="ts">
import { ref, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import AuthLayout from '@/components/auth/AuthLayout.vue'
import LoginForm from '@/components/auth/LoginForm.vue'
import RegisterForm from '@/components/auth/RegisterForm.vue'

export default {
  name: 'AuthView',
  components: {
    AuthLayout,
    LoginForm,
    RegisterForm
  },
  setup() {
    const route = useRoute()
    const activeTab = ref('login')

    const updateFromRoute = () => {
      if (route.name === 'register' || route.path.includes('register')) {
        activeTab.value = 'register'
      } else {
        activeTab.value = 'login'
      }
    }

    onMounted(updateFromRoute)
    watch(() => route.name, updateFromRoute)

    const switchToRegister = () => {
      activeTab.value = 'register'
    }

    const switchToLogin = () => {
      activeTab.value = 'login'
    }

    return {
      activeTab,
      switchToRegister,
      switchToLogin
    }
  }
}
</script>
