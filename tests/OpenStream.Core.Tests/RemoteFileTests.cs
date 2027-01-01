using System.Net;
using System.Net.Http.Headers;
using OpenStream.Core.Models;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class RemoteFileTests
{
    private static readonly byte[] Film = Enumerable.Range(0, 9_000_000).Select(index => (byte)(index * 31 / 7)).ToArray();

    [Fact]
    public async Task ReadsTheWholeFileThroughDroppedConnections()
    {
        var file = new RemoteFile(new HttpClient(new Server { DropAfter = 700_000 }), new StreamSource { Url = "https://x.test/film.mkv" });
        Assert.True(await file.Ready);

        using var reader = file.Open();
        Assert.Equal(Film, ReadAll(reader));
    }

    [Fact]
    public async Task TheStartAndTheIndexNeedNoFurtherRequests()
    {
        var server = new Server();
        var file = new RemoteFile(new HttpClient(server), new StreamSource { Url = "https://x.test/film.mkv" });
        Assert.True(await file.Ready);
        var before = server.Requests;

        using var reader = file.Open();
        var buffer = new byte[1000];
        Assert.True(reader.Seek(Film.Length - 5000));
        Assert.Equal(1000, reader.Read(buffer));
        Assert.Equal(Film.AsSpan(Film.Length - 5000, 1000).ToArray(), buffer);
        Assert.True(reader.Seek(100));
        Assert.Equal(1000, reader.Read(buffer));
        Assert.Equal(Film.AsSpan(100, 1000).ToArray(), buffer);

        Assert.Equal(2, before);
        Assert.Equal(before, server.Requests);
    }

    [Fact]
    public async Task AServerThatIgnoresRangesIsLeftToThePlayer() =>
        Assert.False(await new RemoteFile(
            new HttpClient(new Server { Ranges = false }), new StreamSource { Url = "https://x.test/film.mkv" }).Ready);

    [Fact]
    public async Task CancelEndsAWaitingRead()
    {
        var server = new Server();
        var file = new RemoteFile(new HttpClient(server), new StreamSource { Url = "https://x.test/film.mkv" });
        Assert.True(await file.Ready);
        server.Hang = true;

        using var reader = file.Open();
        reader.Seek(6_000_000);
        var read = Task.Run(() => reader.Read(new byte[1000]));
        await Task.Delay(100);
        reader.Cancel();

        Assert.Equal(-1, await read.WaitAsync(TimeSpan.FromSeconds(5)));
    }

    private static byte[] ReadAll(RemoteFile.Reader reader)
    {
        using var output = new MemoryStream();
        var buffer = new byte[100_000];
        int read;
        while ((read = reader.Read(buffer)) > 0)
        {
            output.Write(buffer, 0, read);
        }

        return output.ToArray();
    }

    private sealed class Server : HttpMessageHandler
    {
        public int DropAfter { get; init; } = int.MaxValue;

        public bool Ranges { get; init; } = true;

        public bool Hang { get; set; }

        public int Requests;

        protected override async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellation)
        {
            Interlocked.Increment(ref Requests);
            if (Hang)
            {
                await Task.Delay(Timeout.Infinite, cancellation);
            }

            if (!Ranges)
            {
                return new HttpResponseMessage(HttpStatusCode.OK) { Content = new ByteArrayContent(Film) };
            }

            var range = request.Headers.Range!.Ranges.Single();
            var from = range.From ?? Film.Length - range.To!.Value;
            // The headers promise the rest of the file; the body stops early.
            var body = Film.AsSpan((int)from, (int)Math.Min(Film.Length - from, DropAfter)).ToArray();
            var content = new StreamContent(new MemoryStream(body));
            content.Headers.ContentRange = new ContentRangeHeaderValue(from, Film.Length - 1, Film.Length);
            return new HttpResponseMessage(HttpStatusCode.PartialContent) { Content = content };
        }
    }
}
