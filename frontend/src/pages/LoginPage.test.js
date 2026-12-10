import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import LoginPage from './LoginPage';

const mockNavigate = jest.fn();
const mockLogin = jest.fn();

jest.mock('react-router-dom', () => ({
  Link: ({ to, children, ...rest }) => <a href={to} {...rest}>{children}</a>,
  useNavigate: () => mockNavigate,
}), { virtual: true });
jest.mock('../context/AuthContext', () => ({ useAuth: () => ({ login: mockLogin }) }));

beforeEach(() => jest.clearAllMocks());

test('logs in and goes to the dashboard', async () => {
  mockLogin.mockResolvedValue();
  render(<LoginPage />);
  userEvent.type(screen.getByLabelText('E-mail'), 'maria@example.com');
  userEvent.type(screen.getByLabelText('Senha'), 'segredo-123');
  userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
  await waitFor(() => expect(mockNavigate).toHaveBeenCalledWith('/dashboard', { replace: true }));
  expect(mockLogin).toHaveBeenCalledWith('maria@example.com', 'segredo-123');
});

test('shows the server message when credentials are wrong and stays on the page', async () => {
  mockLogin.mockRejectedValue({ response: { status: 401, data: { error: 'E-mail ou senha incorretos.' } } });
  render(<LoginPage />);
  userEvent.type(screen.getByLabelText('E-mail'), 'maria@example.com');
  userEvent.type(screen.getByLabelText('Senha'), 'errada');
  userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha incorretos.');
  expect(mockNavigate).not.toHaveBeenCalled();
});

test('explains a network failure and links to password recovery', async () => {
  mockLogin.mockRejectedValue(new Error('Network Error'));
  render(<LoginPage />);
  expect(screen.getByRole('link', { name: 'Esqueci minha senha' })).toHaveAttribute('href', '/forgot-password');
  userEvent.type(screen.getByLabelText('E-mail'), 'a@b.co');
  userEvent.type(screen.getByLabelText('Senha'), 'x');
  userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível conectar ao servidor.');
});

test('the password field can be revealed', () => {
  render(<LoginPage />);
  const input = screen.getByLabelText('Senha');
  expect(input).toHaveAttribute('type', 'password');
  userEvent.click(screen.getByRole('button', { name: 'Mostrar senha' }));
  expect(input).toHaveAttribute('type', 'text');
});
