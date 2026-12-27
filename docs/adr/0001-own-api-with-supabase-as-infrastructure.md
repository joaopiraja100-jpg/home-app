# Our own Go API, with Supabase as infrastructure only

The app talks only to our own API, written in Go. Supabase provides PostgreSQL, authentication and photo storage, but the app never reads or writes data in it directly, and we do not use its edge functions. Rules stay in one place we control and can test, and Supabase can be replaced without changing the app. We accept writing endpoints that Supabase would have generated; learning Go is also a goal of the project.
