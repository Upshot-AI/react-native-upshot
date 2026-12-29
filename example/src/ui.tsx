import React, { createContext, useContext, useState } from 'react';
import {
  Alert,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import type { KeyboardTypeOptions } from 'react-native';
import { addLog, short } from './log';

/** Logs the response and shows it in an alert, like showAPIResult in the iOS Sample. */
export function showResult(title: string, response: unknown, summary = '') {
  addLog(true, `${title} → ${short(response)}`);
  const json = JSON.stringify(response, null, 2) ?? '';
  Alert.alert(title, [summary, short(json, 1500)].filter(Boolean).join('\n\n'));
}

export function showError(title: string, error: unknown) {
  const message = error instanceof Error ? error.message : String(error);
  addLog(false, `${title} → ${message}`);
  Alert.alert(title, `Error: ${message}`);
}

export async function callApi<T>(
  title: string,
  call: () => Promise<T>,
  summary?: (result: T) => string
) {
  try {
    const result = await call();
    showResult(title, result, summary?.(result));
  } catch (error) {
    showError(title, error);
  }
}

export function Button(props: { title: string; onPress: () => void; disabled?: boolean; danger?: boolean }) {
  return (
    <Pressable
      testID={props.title}
      accessibilityRole="button"
      disabled={props.disabled}
      onPress={props.onPress}
      style={({ pressed }) => [
        styles.button,
        props.danger && styles.danger,
        (pressed || props.disabled) && styles.dimmed,
      ]}>
      <Text style={styles.buttonText}>{props.title}</Text>
    </Pressable>
  );
}

export function Row(props: { title: string; onPress: () => void }) {
  return (
    <Pressable
      testID={props.title}
      accessibilityRole="button"
      onPress={props.onPress}
      style={({ pressed }) => [styles.row, pressed && styles.rowPressed]}>
      <Text style={styles.rowText}>{props.title}</Text>
    </Pressable>
  );
}

export const SectionTitle = ({ children }: { children: string }) => (
  <Text style={styles.section}>{children}</Text>
);

export function Field(props: {
  label?: string;
  placeholder: string;
  value: string;
  onChange: (value: string) => void;
  keyboardType?: KeyboardTypeOptions;
}) {
  return (
    <View style={styles.field}>
      {props.label ? <Text style={styles.label}>{props.label}</Text> : null}
      <TextInput
        testID={`${props.label ?? props.placeholder} input`}
        style={styles.input}
        placeholder={props.placeholder}
        placeholderTextColor="#8a8a8a"
        value={props.value}
        onChangeText={props.onChange}
        keyboardType={props.keyboardType}
        autoCapitalize="none"
        autoCorrect={false}
      />
    </View>
  );
}

export function Segments<T>(props: {
  label: string;
  options: ReadonlyArray<readonly [string, T]>;
  value: T;
  onChange: (value: T) => void;
}) {
  return (
    <View style={styles.field}>
      <Text style={styles.label}>{props.label}</Text>
      <View style={styles.segments}>
        {props.options.map(([title, value]) => (
          <Pressable
            key={title}
            testID={`${props.label} ${title}`}
            style={[styles.segment, props.value === value && styles.segmentOn]}
            onPress={() => props.onChange(value)}>
            <Text style={props.value === value ? styles.segmentTextOn : styles.segmentText}>{title}</Text>
          </Pressable>
        ))}
      </View>
    </View>
  );
}

export const Form = ({ children }: { children: React.ReactNode }) => (
  <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
    <ScrollView
      style={styles.flex}
      contentContainerStyle={styles.form}
      keyboardShouldPersistTaps="handled">
      {children}
    </ScrollView>
  </KeyboardAvoidingView>
);

/* Prompt: Alert with text fields, which React Native has on iOS only. */

export type PromptOptions = {
  title: string;
  message?: string;
  fields: Array<{ placeholder: string; keyboardType?: KeyboardTypeOptions }>;
  actions: Array<{ title: string; onPress: (values: string[]) => void }>;
};

const PromptContext = createContext<(options: PromptOptions) => void>(() => {});
export const usePrompt = () => useContext(PromptContext);

/** A plain view, not a Modal: the SDK must be able to present over the app's root screen. */
export function PromptProvider({ children }: { children: React.ReactNode }) {
  const [prompt, setPrompt] = useState<PromptOptions | null>(null);
  const [values, setValues] = useState<string[]>([]);
  const open = React.useCallback((options: PromptOptions) => {
    setValues(options.fields.map(() => ''));
    setPrompt(options);
  }, []);
  return (
    <PromptContext.Provider value={open}>
      {children}
      {prompt ? (
        <KeyboardAvoidingView style={styles.overlay} behavior="padding">
          <View style={styles.prompt}>
            <Text style={styles.promptTitle}>{prompt.title}</Text>
            {prompt.message ? <Text style={styles.promptMessage}>{prompt.message}</Text> : null}
            {prompt.fields.map((field, index) => (
              <Field
                key={field.placeholder}
                placeholder={field.placeholder}
                keyboardType={field.keyboardType}
                value={values[index] ?? ''}
                onChange={(text) => setValues((old) => old.map((v, i) => (i === index ? text : v)))}
              />
            ))}
            {prompt.actions.map((action) => (
              <Button
                key={action.title}
                title={action.title}
                onPress={() => {
                  setPrompt(null);
                  action.onPress(values.map((v) => v.trim()));
                }}
              />
            ))}
            <Button title="Cancel" danger onPress={() => setPrompt(null)} />
          </View>
        </KeyboardAvoidingView>
      ) : null}
    </PromptContext.Provider>
  );
}

export const styles = StyleSheet.create({
  flex: { flex: 1 },
  form: { padding: 16, gap: 10, paddingBottom: 40 },
  top: { padding: 16, gap: 10 },
  button: { backgroundColor: '#1f6feb', borderRadius: 8, padding: 12, alignItems: 'center' },
  danger: { backgroundColor: '#c62828' },
  dimmed: { opacity: 0.5 },
  buttonText: { color: '#fff', fontSize: 16, fontWeight: '600' },
  row: { paddingVertical: 15, paddingHorizontal: 16, borderBottomWidth: 1, borderColor: '#e3e3e3' },
  rowPressed: { backgroundColor: '#eef4ff' },
  rowText: { fontSize: 16, color: '#1a1a1a' },
  section: { fontSize: 13, fontWeight: '700', color: '#666', paddingHorizontal: 16, paddingTop: 18, paddingBottom: 6 },
  field: { gap: 4 },
  label: { fontSize: 13, color: '#444' },
  input: { borderWidth: 1, borderColor: '#c4c4c4', borderRadius: 6, padding: 10, fontSize: 15, color: '#1a1a1a', backgroundColor: '#fff' },
  segments: { flexDirection: 'row', borderWidth: 1, borderColor: '#1f6feb', borderRadius: 6, overflow: 'hidden' },
  segment: { flex: 1, paddingVertical: 8, alignItems: 'center' },
  segmentOn: { backgroundColor: '#1f6feb' },
  segmentText: { color: '#1f6feb' },
  segmentTextOn: { color: '#fff' },
  overlay: { ...StyleSheet.absoluteFill, backgroundColor: 'rgba(0,0,0,0.45)', justifyContent: 'center', padding: 24 },
  prompt: { backgroundColor: '#fff', borderRadius: 12, padding: 16, gap: 10 },
  promptTitle: { fontSize: 17, fontWeight: '700', color: '#1a1a1a' },
  promptMessage: { color: '#444' },
  mono: { fontSize: 11, fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace', color: '#1a1a1a', marginBottom: 4 },
  fail: { color: '#c62828' },
});
