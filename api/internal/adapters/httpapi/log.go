package httpapi

import (
	"context"
	"log/slog"
	"net/http"
	"time"

	"github.com/google/uuid"
)

// entry is what the log says about a request. It has only known fields, never an address,
// a body or anything else that could have what a person typed. See docs/observability.md.
type entry struct {
	route   string
	home    string
	person  string
	change  string
	outcome string
	reason  string
	err     error
}

type entryKey struct{}

// entryOf is only called behind logged.
func entryOf(ctx context.Context) *entry {
	return ctx.Value(entryKey{}).(*entry)
}

type statusWriter struct {
	http.ResponseWriter
	status int
}

func (writer *statusWriter) WriteHeader(status int) {
	writer.status = status
	writer.ResponseWriter.WriteHeader(status)
}

// logged writes one line for each request.
func logged(logger *slog.Logger, next http.Handler) http.Handler {
	return http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		started, entry, writer := time.Now(), &entry{}, &statusWriter{response, http.StatusOK}
		next.ServeHTTP(writer, request.WithContext(context.WithValue(request.Context(), entryKey{}, entry)))

		level := slog.LevelInfo
		attributes := []slog.Attr{
			slog.Int("status", writer.status),
			slog.Int64("milliseconds", time.Since(started).Milliseconds()),
		}
		for _, field := range []struct{ name, value string }{
			{"route", entry.route},
			{"home", entry.home},
			{"person", entry.person},
			{"change", entry.change},
			{"outcome", entry.outcome},
			{"reason", entry.reason},
		} {
			if field.value != "" {
				attributes = append(attributes, slog.String(field.name, field.value))
			}
		}
		if entry.err != nil {
			level = slog.LevelError
			attributes = append(attributes, slog.String("error", entry.err.Error()))
		}
		logger.LogAttrs(request.Context(), level, "request", attributes...)
	})
}

// idOnly is empty for anything that is not an ID, because a wrong address or header can have any text.
func idOnly(value string) string {
	id, err := uuid.Parse(value)
	if err != nil {
		return ""
	}
	return id.String()
}
