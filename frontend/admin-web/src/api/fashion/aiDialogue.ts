import { fashionRequest } from './client'
import type { RuoYiResult } from './types'

export type DialogueCapability = 'requirement' | 'product' | 'styling'

export interface DialogueTestRequest {
  capability: DialogueCapability
  message: string
  context: string[]
}

export interface DialogueTestResult {
  result: Record<string, unknown>
  mode: string
}

export const runDialogueTest = (body: DialogueTestRequest, signal: AbortSignal) =>
  fashionRequest<RuoYiResult<DialogueTestResult>, DialogueTestRequest>({
    path: 'ai-dialogue/test', method: 'post', body, signal, timeoutMs: 30_000,
    repeatSubmit: false
  })
