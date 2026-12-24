class ScrumLanguage < Formula
  desc "Programming language with epics, user stories and acceptance criteria"
  homepage "https://github.com/janvanwassenhove/scrum"
  url "https://github.com/janvanwassenhove/scrum/releases/download/v2.2.0/scrum-portable.tar.gz"
  version "2.2.0"
  sha256 "c539a67270515fb62fd70761441f95fd30ce7e336b1e84d9039201faaa6d126f"
  license "GPL-3.0-only"

  depends_on "openjdk"

  def install
    libexec.install "bin", "lib", "examples", "docs"
    (bin/"scrum").write_env_script libexec/"bin/scrum", PATH: "#{formula_opt_bin("openjdk")}:$PATH"
  end

  test do
    (testpath/"hello.scrum").write "SAY \"Hello\"\n"
    assert_equal "Hello", shell_output("#{bin}/scrum hello.scrum").strip
  end
end
