import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { LoginPage, OAuthCallbackPage, VerifyEmailPage } from "./AuthPages";
import { useAuth } from "./AuthContext";
import { authRequest, getAuthProviders } from "./authApi";

jest.mock("react-router-dom", () => ({
  Link: "a",
  useLocation: () => ({ search: "?email=person%40example.com", state: {} }),
  useNavigate: () => jest.fn(),
}));

jest.mock("./AuthContext", () => ({
  useAuth: jest.fn(),
}));

jest.mock("./authApi", () => ({
  API_BASE_URL: "/api",
  authRequest: jest.fn(),
  getAuthProviders: jest.fn(),
  getGoogleSignInUrl: () => "http://localhost:8080/api/oauth2/authorization/google",
}));

describe("email verification page", () => {
  beforeEach(() => {
    useAuth.mockReset().mockReturnValue({ saveSession: jest.fn() });
    authRequest.mockReset();
    getAuthProviders.mockReset().mockResolvedValue({ google: false });
  });

  function renderPage() {
    return render(<VerifyEmailPage />);
  }

  test("saves the verified session and shows a success action", async () => {
    const session = { token: "signed-jwt", email: "person@example.com", name: "Person", role: "USER" };
    const saveSession = jest.fn();
    useAuth.mockReturnValue({ saveSession });
    authRequest.mockResolvedValue(session);
    renderPage();

    fireEvent.change(screen.getByLabelText("Verification code"), { target: { value: "123456" } });
    fireEvent.click(screen.getByRole("button", { name: "Verify email" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Your email is verified and you are signed in.");
    expect(authRequest).toHaveBeenCalledWith("/auth/verify-email", {
      email: "person@example.com",
      code: "123456",
    });
    expect(saveSession).toHaveBeenCalledWith(session);
    expect(screen.getByRole("button", { name: "Continue" })).toBeInTheDocument();
  });

  test("shows an API error and keeps the verification form available", async () => {
    const saveSession = jest.fn();
    useAuth.mockReturnValue({ saveSession });
    authRequest.mockRejectedValue(new Error("Invalid or expired verification code"));
    renderPage();

    fireEvent.change(screen.getByLabelText("Verification code"), { target: { value: "000000" } });
    fireEvent.click(screen.getByRole("button", { name: "Verify email" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid or expired verification code");
    expect(screen.getByRole("button", { name: "Verify email" })).toBeInTheDocument();
    expect(saveSession).not.toHaveBeenCalled();
  });

  test("shows Google sign-in only when the backend OAuth profile is enabled", async () => {
    useAuth.mockReturnValue({ saveSession: jest.fn() });
    getAuthProviders.mockResolvedValue({ google: true });
    render(<LoginPage />);

    expect(await screen.findByRole("link", { name: "Continue with Google" })).toHaveAttribute(
      "href", "http://localhost:8080/api/oauth2/authorization/google",
    );
  });

  test("does not show Google sign-in when the backend OAuth profile is disabled", async () => {
    useAuth.mockReturnValue({ saveSession: jest.fn() });
    getAuthProviders.mockResolvedValue({ google: false });
    render(<LoginPage />);

    await waitFor(() => expect(getAuthProviders).toHaveBeenCalled());
    expect(screen.queryByRole("link", { name: "Continue with Google" })).not.toBeInTheDocument();
  });

  test("validates the OAuth handoff JWT with the backend before saving a session", async () => {
    const saveSession = jest.fn();
    useAuth.mockReturnValue({ saveSession });
    const previousFetch = global.fetch;
    global.fetch = jest.fn().mockResolvedValue({
      ok: true,
      json: async () => ({ email: "person@example.com", name: "Person", role: "USER" }),
    });
    window.history.replaceState(null, "", "/auth/callback#token=signed-jwt");

    try {
      render(<OAuthCallbackPage />);

      await waitFor(() => expect(saveSession).toHaveBeenCalledWith({
        email: "person@example.com", name: "Person", role: "USER", token: "signed-jwt",
      }));
      expect(global.fetch).toHaveBeenCalledWith("/api/auth/me", {
        headers: { Authorization: "Bearer signed-jwt", Accept: "application/json" },
      });
      expect(window.location.hash).toBe("");
    } finally {
      global.fetch = previousFetch;
      window.history.replaceState(null, "", "/");
    }
  });

  test("does not create a session when backend JWT validation fails", async () => {
    const saveSession = jest.fn();
    useAuth.mockReturnValue({ saveSession });
    const previousFetch = global.fetch;
    global.fetch = jest.fn().mockResolvedValue({ ok: false, json: async () => ({}) });
    window.history.replaceState(null, "", "/auth/callback#token=invalid-jwt");

    try {
      render(<OAuthCallbackPage />);

      expect(await screen.findByText("Could not verify your Google sign-in. Please try again.")).toBeInTheDocument();
      expect(saveSession).not.toHaveBeenCalled();
      expect(window.location.hash).toBe("");
    } finally {
      global.fetch = previousFetch;
      window.history.replaceState(null, "", "/");
    }
  });
});
