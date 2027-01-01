export default function Home() {
  return (
      <main className="flex min-h-screen flex-col items-center justify-center bg-background text-foreground">
        <div className="flex flex-col items-center gap-6 text-center">
          <h1 className="text-5xl font-bold tracking-tight">
            StreamFlow
          </h1>

          <p className="max-w-lg text-lg text-zinc-400">
            Your multimedia processing and streaming platform.
          </p>

          <p className="text-sm text-zinc-500">
            Upload, process and stream your media.
          </p>
        </div>
      </main>
  );
}