import api from './api'

export const testBackendConnection = async () => {
  try {
    const response = await api.get('/test')
    console.log('Backend Connected:', response.data)
  } catch (error) {
    console.error('Backend Connection Failed:', error)
  }
}