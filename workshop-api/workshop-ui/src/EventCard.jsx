function EventCard({
  event,
  onBookSeat,
  onDeleteEvent,
  booking = false,
  deleting = false,
}) {
  const seatsLeft = Math.max(0, event.capacity - event.registered)
  const isFull = seatsLeft === 0
  const fillRatio = event.capacity > 0 ? event.registered / event.capacity : 1
  const fillPercent = Math.min(100, Math.round(fillRatio * 100))

  const categorySlug = (event.category || '')
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')

  let progressColorClass = 'progress-green'
  if (isFull) {
    progressColorClass = 'progress-red'
  } else if (fillRatio > 0.8) {
    progressColorClass = 'progress-amber'
  }

  function handleDeleteClick() {
    if (window.confirm(`Delete "${event.title}"?`)) {
      onDeleteEvent?.(event.id)
    }
  }

  const busy = booking || deleting

  return (
    <article className="event-card">
      <div className="event-card-header">
        <span className={`category-badge category-${categorySlug}`}>
          {event.category}
        </span>

        {isFull && <span className="full-badge">FULL</span>}
      </div>

      <div>
        <h2 className="event-title">{event.title}</h2>
        <p className="event-venue">{event.venue}</p>
      </div>

      <div className="event-capacity">
        <div
          className="progress-track"
          role="progressbar"
          aria-label="Event registration capacity"
          aria-valuenow={event.registered}
          aria-valuemin={0}
          aria-valuemax={event.capacity}
        >
          <div
            className={`progress-fill ${progressColorClass}`}
            style={{ width: `${fillPercent}%` }}
          />
        </div>

        <p className="event-seats-text">
          {event.registered} / {event.capacity} registered · {seatsLeft}{' '}
          {seatsLeft === 1 ? 'seat' : 'seats'} left
        </p>

        <div className="event-actions">
          <button
            type="button"
            className="btn btn-book"
            onClick={() => onBookSeat?.(event.id)}
            disabled={isFull || busy}
          >
            {isFull ? 'Full' : booking ? 'Booking…' : 'Book a seat'}
          </button>

          <button
            type="button"
            className="btn btn-delete"
            onClick={handleDeleteClick}
            disabled={busy}
          >
            {deleting ? 'Deleting…' : 'Delete'}
          </button>
        </div>
      </div>
    </article>
  )
}

export default EventCard
