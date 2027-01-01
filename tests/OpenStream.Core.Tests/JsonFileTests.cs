using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class JsonFileTests
{
    [Fact]
    public void RoundTripsAStoredValue()
    {
        var path = Path.Combine(Path.GetTempPath(), "openstream-json-" + Guid.NewGuid().ToString("N") + ".json");
        try
        {
            var value = new StoredValue { Name = "Watch Later", Count = 3 };
            JsonFile.Save(path, value);

            var loaded = JsonFile.Load(path, () => new StoredValue());

            Assert.Equal("Watch Later", loaded.Name);
            Assert.Equal(3, loaded.Count);
        }
        finally
        {
            File.Delete(path);
        }
    }

    [Fact]
    public void MissingFileReturnsTheFallback()
    {
        var loaded = JsonFile.Load(
            Path.Combine(Path.GetTempPath(), "openstream-missing-" + Guid.NewGuid().ToString("N") + ".json"),
            () => new StoredValue { Name = "fallback" });

        Assert.Equal("fallback", loaded.Name);
    }

    [Fact]
    public void BrokenFileIsQuarantinedAndDoesNotThrow()
    {
        var path = Path.Combine(Path.GetTempPath(), "openstream-broken-" + Guid.NewGuid().ToString("N") + ".json");
        try
        {
            File.WriteAllText(path, "{ this is not json");

            var loaded = JsonFile.Load(path, () => new StoredValue { Name = "fallback" });

            Assert.Equal("fallback", loaded.Name);
            Assert.False(File.Exists(path));
            Assert.NotEmpty(Directory.GetFiles(Path.GetDirectoryName(path)!, Path.GetFileName(path) + ".corrupt-*"));
        }
        finally
        {
            foreach (var file in Directory.GetFiles(Path.GetDirectoryName(path)!, Path.GetFileName(path) + "*"))
            {
                File.Delete(file);
            }
        }
    }

    private sealed class StoredValue
    {
        public string Name { get; set; } = "";

        public int Count { get; set; }
    }
}
