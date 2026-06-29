import { NativeModules, Platform } from 'react-native';

type BubbleModuleType = {
  show(id: string): void;
  hide(id: string): void;
  updateCount(id: string, count: number): void;
};

const BubbleNative: BubbleModuleType | undefined =
  Platform.OS === 'android'
    ? NativeModules.Bubble
    : undefined;

const Bubble: BubbleModuleType = {
  show: (id: string) => {
    BubbleNative?.show(id);
  },

  hide: (id: string) => {
    BubbleNative?.hide(id);
  },

  updateCount: (id: string, count: number) => {
    BubbleNative?.updateCount(id, count);
  },
};

export default Bubble;