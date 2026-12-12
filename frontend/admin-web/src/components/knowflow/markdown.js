import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'
const markdown = new MarkdownIt({ html: false, breaks: true, linkify: true })
export const renderMarkdown = content => DOMPurify.sanitize(markdown.render(String(content || '')))
