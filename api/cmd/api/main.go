// The API that the phones talk to. "api" serves it, and "api migrate" only brings the database up to date.
//
// Everything that depends on where it runs comes from the environment:
//
//	DATABASE_URL       the PostgreSQL database
//	IDENTITY_ISSUER    who issues the logins
//	IDENTITY_KEYS_URL  where the issuer publishes its public keys
//	PORT               8080 if it is not set
package main

import (
	"cmp"
	"context"
	"errors"
	"fmt"
	"log/slog"
	"net"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/adapters/database"
	"ourhome.app/api/internal/adapters/httpapi"
	changespostgres "ourhome.app/api/internal/changes/postgres"
)

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, nil))
	if err := run(logger, os.Args[1:]); err != nil {
		logger.Error("the API stopped", "error", err.Error())
		os.Exit(1)
	}
}

func run(logger *slog.Logger, arguments []string) error {
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	pool, err := connect(ctx)
	if err != nil {
		return err
	}
	defer pool.Close()

	switch {
	case len(arguments) == 0:
		return serve(ctx, logger, pool)
	case len(arguments) == 1 && arguments[0] == "migrate":
		return database.Migrate(ctx, pool)
	default:
		return errors.New(`unknown command, use nothing or "migrate"`)
	}
}

func connect(ctx context.Context) (*pgxpool.Pool, error) {
	address, err := setting("DATABASE_URL")
	if err != nil {
		return nil, err
	}
	config, err := pgxpool.ParseConfig(address)
	if err != nil {
		// The error repeats the address, which has a password.
		return nil, errors.New("DATABASE_URL is not a valid address")
	}
	return pgxpool.NewWithConfig(ctx, config)
}

func serve(ctx context.Context, logger *slog.Logger, pool *pgxpool.Pool) error {
	issuer, issuerErr := setting("IDENTITY_ISSUER")
	keysURL, keysErr := setting("IDENTITY_KEYS_URL")
	if err := errors.Join(issuerErr, keysErr); err != nil {
		return err
	}
	handler, err := httpapi.NewHandler(
		changespostgres.UnitOfWork{Database: pool}, changespostgres.Reader{Database: pool},
		httpapi.Identity{Issuer: issuer, KeysURL: keysURL}, logger,
	)
	if err != nil {
		return err
	}
	server := &http.Server{
		Addr:              net.JoinHostPort("", cmp.Or(os.Getenv("PORT"), "8080")),
		Handler:           handler,
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       15 * time.Second,
		WriteTimeout:      30 * time.Second,
		IdleTimeout:       2 * time.Minute,
		ErrorLog:          slog.NewLogLogger(logger.Handler(), slog.LevelError),
	}

	stopped := make(chan error, 1)
	go func() {
		<-ctx.Done()
		// Lets the requests that already started finish.
		finishing, cancel := context.WithTimeout(context.WithoutCancel(ctx), 10*time.Second)
		defer cancel()
		stopped <- server.Shutdown(finishing)
	}()
	logger.Info("the API started", "address", server.Addr)
	if err := server.ListenAndServe(); !errors.Is(err, http.ErrServerClosed) {
		return err
	}
	return <-stopped
}

func setting(name string) (string, error) {
	value := os.Getenv(name)
	if value == "" {
		return "", fmt.Errorf("%s is not set", name)
	}
	return value, nil
}
