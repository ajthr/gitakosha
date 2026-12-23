import type { Schema } from 'api-client'
import { Link } from './navigation'
import { versePath } from './routes.mjs'
import './chapters.css'

export function Chapters({ chapters }: { chapters: Schema['Chapter'][] }) {
  return <section>
    <h1>All 18 Chapters of the Bhagavad Gita</h1>
    <p className="intro">The text has 700 verses in the traditional (Śaṅkara) count. Open a chapter to read its Sanskrit, IAST and English translations.</p>
    <ul className="chapters-grid">
      {chapters.map(chapter => <li key={chapter.id}>
        <Link to={versePath(chapter.id, 1)} className="card-link chapter-card"
          aria-label={`Chapter ${chapter.id}: ${chapter.name_en} · ${chapter.verse_count} verses`}>
          <div className="chapter-card-meta"><strong>Chapter {chapter.id}</strong><span>{chapter.verse_count} verses</span></div>
          <div className="chapter-card-name" lang="sa">{chapter.name_sa}</div>
          <div className="chapter-card-en">{chapter.name_en}</div>
          {chapter.summary && <p>{chapter.summary}</p>}
          <span className={chapter.has_commentary ? 'chapter-card-footer has-analysis' : 'chapter-card-footer'}>
            {chapter.has_commentary ? '★ word-by-word + commentary' : 'Text + translation'}
          </span>
        </Link>
      </li>)}
    </ul>
  </section>
}
