import Editor, { loader } from '@monaco-editor/react'
import * as monaco from 'monaco-editor'
import EditorWorker from 'monaco-editor/editor/editor.worker?worker'

// 편집기와 작업자의 로컬 번들 연결
self.MonacoEnvironment = {
    getWorker() {
        return new EditorWorker()
    }
}
loader.config({ monaco })

interface CodeEditorProps {
    language: string
    path: string
    label: string
    value: string
    readOnly: boolean
    onChange: (value: string) => void
}

export default function CodeEditor({ language, path, label, value, readOnly, onChange }: CodeEditorProps) {
    return (
        <Editor
            height="490px"
            language={language}
            path={path}
            value={value}
            onChange={value => onChange(value ?? '')}
            loading="편집기를 불러오는 중입니다."
            options={{
                readOnly,
                ariaLabel: label,
                fontSize: 13,
                fontFamily: '"SFMono-Regular", Consolas, "Liberation Mono", monospace',
                lineNumbers: 'on',
                tabSize: 4,
                insertSpaces: true,
                detectIndentation: false,
                automaticLayout: true,
                minimap: { enabled: false },
                scrollBeyondLastLine: false,
                padding: { top: 20, bottom: 20 },
                quickSuggestions: false,
                suggestOnTriggerCharacters: false,
                wordBasedSuggestions: 'off',
                inlineSuggest: { enabled: false }
            }}
        />
    )
}
