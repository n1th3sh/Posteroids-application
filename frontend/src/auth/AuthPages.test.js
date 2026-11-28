import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { RegisterPage } from "./AuthPages";
import { useAuth } from "./AuthContext";
import { authRequest } from "./authApi";

jest.mock("react-router-dom", () => ({
  Link: "a",
  useLocation: () => ({ search: "?email=person%40example.com", state: {} }),
  useNavigate: () => jest.fn(),
}));

jest.mock("./AuthContext", () => ({
  useAuth: jest.fn(),
}));

jest.mock("./authApi", () => ({
  authRequest: jest.fn(),
}));

describe("email registration", () => {
  beforeEach(() => {
    useAuth.mockReset().mockReturnValue({ saveSession: jest.fn() });
    authRequest.mockReset();
  });

  test("saves the new session after registration", async () => {
    const session = { token: "signed-jwt", email: "person@example.com", name: "Person", role: "USER" };
    const saveSession = jest.fn();
    useAuth.mockReturnValue({ saveSession });
    authRequest.mockResolvedValue(session);
    render(<RegisterPage />);

    fireEvent.change(screen.getByLabelText("Name"), { target: { value: "Person" } });
    fireEvent.change(screen.getByLabelText("Email address"), { target: { value: "person@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "secure-pass-123" } });
    fireEvent.change(screen.getByLabelText("Confirm password"), { target: { value: "secure-pass-123" } });
    fireEvent.click(screen.getByRole("button", { name: "Create account" }));

    await waitFor(() => expect(authRequest).toHaveBeenCalledWith("/auth/register", {
      name: "Person", email: "person@example.com", password: "secure-pass-123",
    }));
    expect(saveSession).toHaveBeenCalledWith(session);
  });

});
