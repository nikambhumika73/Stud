import { useState } from 'react'

const CATEGORIES = ['Tech', 'Cultural', 'Sports', 'Career', 'Club']

function EventForm({ onEventCreated, apiUrl = 'http://localhost:8081/api/events' }) {
  const [title, setTitle] = useState('')
  const [venue, setVenue] = useState('')
  const [category, setCategory] = useState('')
  const [capacity, setCapacity] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setSubmitting(true)

    try {
      const response = await fetch(apiUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          title,
          venue,
          category,
          capacity: capacity === '' ? 0 : Number(capacity),
        }),
      })

      let data = null
      try {
        data = await response.json()
      } catch {
        data = null
      }

      if (!response.ok) {
        setError(data?.error || `Failed to create event (${response.status})`)
        return
      }

      onEventCreated(data)
      setTitle('')
      setVenue('')
      setCategory('')
      setCapacity('')
    } catch (err) {
      setError(err.message || 'Failed to create event.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="event-form" onSubmit={handleSubmit} noValidate>
      <h2 className="event-form-title">Add New Event</h2>

      {error && (
        <p className="status-message status-error" role="alert">
          {error}
        </p>
      )}

      <div className="event-form-fields">
        <div className="form-field">
          <label htmlFor="event-title" className="form-label">
            Title
          </label>
          <input
            id="event-title"
            className="form-input"
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="e.g. Cloud Workshop"
          />
        </div>

        <div className="form-field">
          <label htmlFor="event-venue" className="form-label">
            Venue
          </label>
          <input
            id="event-venue"
            className="form-input"
            type="text"
            value={venue}
            onChange={(e) => setVenue(e.target.value)}
            placeholder="e.g. Room 101"
          />
        </div>

        <div className="form-field">
          <label htmlFor="event-category" className="form-label">
            Category
          </label>
          <select
            id="event-category"
            className="form-input"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
          >
            <option value="">Select category</option>
            {CATEGORIES.map((cat) => (
              <option key={cat} value={cat}>
                {cat}
              </option>
            ))}
          </select>
        </div>

        <div className="form-field form-field-capacity">
          <label htmlFor="event-capacity" className="form-label">
            Capacity
          </label>
          <input
            id="event-capacity"
            className="form-input"
            type="number"
            value={capacity}
            onChange={(e) => setCapacity(e.target.value)}
            placeholder="e.g. 50"
          />
        </div>

        <button type="submit" className="btn btn-primary" disabled={submitting}>
          {submitting ? 'Adding…' : 'Add Event'}
        </button>
      </div>
    </form>
  )
}

export default EventForm
