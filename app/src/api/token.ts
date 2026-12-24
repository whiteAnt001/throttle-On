import AsyncStorage from '@react-native-async-storage/async-storage';
import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

const KEY = 'token';
const isWeb = Platform.OS === 'web'; // SecureStore는 웹을 지원하지 않는다.

export function loadToken() {
  return isWeb ? AsyncStorage.getItem(KEY) : SecureStore.getItemAsync(KEY);
}

export function saveToken(token: string) {
  return isWeb ? AsyncStorage.setItem(KEY, token) : SecureStore.setItemAsync(KEY, token);
}

export function clearToken() {
  return isWeb ? AsyncStorage.removeItem(KEY) : SecureStore.deleteItemAsync(KEY);
}
