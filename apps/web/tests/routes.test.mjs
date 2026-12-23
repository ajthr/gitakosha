import assert from 'node:assert/strict'
import { test } from 'node:test'
import { selectRoute, verseIdPath, versePath } from '../src/routes.mjs'

test('direct verse URLs work at the Pages prefix', () => {
  assert.deepEqual(selectRoute('/gitakosha/2/47/', '/gitakosha/'), { page: 'reader', chapter: 2, number: 47 })
  assert.deepEqual(selectRoute('/gitakosha/chapters/', '/gitakosha/'), { page: 'chapters' })
  assert.deepEqual(selectRoute('/gitakosha/', '/gitakosha/'), { page: 'reader', chapter: 1, number: 1 })
  assert.deepEqual(selectRoute('/gitakosha2/2/47/', '/gitakosha/'), { page: 'missing' })
  assert.deepEqual(selectRoute('/99/1/', '/'), { page: 'missing' })
})

test('stable IDs map to canonical verse URLs', () => {
  assert.equal(verseIdPath('BG-13-001'), '/13/1/')
  assert.equal(verseIdPath('../test'), null)
  assert.equal(versePath(18, 78), '/18/78/')
})
