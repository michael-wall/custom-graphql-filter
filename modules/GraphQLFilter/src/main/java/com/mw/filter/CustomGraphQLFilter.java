package com.mw.filter;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.servlet.BaseFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ReadListener;
import javax.servlet.ServletInputStream;
import javax.servlet.ServletOutputStream;
import javax.servlet.WriteListener;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;

import org.osgi.service.component.annotations.Component;

@Component(
	immediate = true,
	property = {
		"servlet-context-name=",
		"servlet-filter-name=Custom GraphQL Filter",
		"url-pattern=/o/graphql",
		"url-pattern=/o/graphql/*"
	},
	service = Filter.class
)
public class CustomGraphQLFilter extends BaseFilter {

	@Override
	protected void processFilter(
			HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain)
		throws Exception {
		
		boolean blockResponse = false;

		CachedBodyHttpServletRequest wrappedRequest =
			new CachedBodyHttpServletRequest(request);
		CachedBodyHttpServletResponse wrappedResponse =
			new CachedBodyHttpServletResponse(response);

		String requestPayload = new String(
			wrappedRequest.getCachedBody(), StandardCharsets.UTF_8);

		filterChain.doFilter(wrappedRequest, wrappedResponse);

		byte[] responseBytes = wrappedResponse.getCachedBody();
		String responsePayload = new String(
			responseBytes, StandardCharsets.UTF_8);
		
		_log.info(
			String.format(
				"GraphQL [%s %s] | Request: %s | Status: %d | Response: %s",
				request.getMethod(), request.getRequestURI(), requestPayload,
				wrappedResponse.getStatus(), responsePayload));
		
		if (blockResponse) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);	
		} else {
			response.getOutputStream().write(responseBytes);
			response.getOutputStream().flush();	
		}
	}

	@Override
	protected Log getLog() {
		return _log;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CustomGraphQLFilter.class);

	private static class CachedBodyHttpServletRequest
		extends HttpServletRequestWrapper {

		public CachedBodyHttpServletRequest(HttpServletRequest request)
			throws IOException {

			super(request);

			ByteArrayOutputStream baos = new ByteArrayOutputStream();

			try (InputStream is = request.getInputStream()) {
				byte[] buffer = new byte[1024];
				int bytesRead;

				while ((bytesRead = is.read(buffer)) != -1) {
					baos.write(buffer, 0, bytesRead);
				}
			}

			_cachedBody = baos.toByteArray();
		}

		public byte[] getCachedBody() {
			return _cachedBody;
		}

		@Override
		public ServletInputStream getInputStream() {
			final ByteArrayInputStream bais = new ByteArrayInputStream(
				_cachedBody);

			return new ServletInputStream() {

				@Override
				public boolean isFinished() {
					return bais.available() == 0;
				}

				@Override
				public boolean isReady() {
					return true;
				}

				@Override
				public int read() {
					return bais.read();
				}

				@Override
				public void setReadListener(ReadListener readListener) {
				}

			};
		}

		@Override
		public BufferedReader getReader() {
			return new BufferedReader(
				new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
		}

		private final byte[] _cachedBody;

	}

	private static class CachedBodyHttpServletResponse
		extends HttpServletResponseWrapper {

		public CachedBodyHttpServletResponse(HttpServletResponse response) {
			super(response);
		}

		@Override
		public void flushBuffer() throws IOException {
			if (_writer != null) {
				_writer.flush();
			}
			else if (_outputStream != null) {
				_outputStream.flush();
			}
		}

		public byte[] getCachedBody() throws IOException {
			flushBuffer();

			return _baos.toByteArray();
		}

		@Override
		public ServletOutputStream getOutputStream() {
			if (_outputStream == null) {
				_outputStream = new ServletOutputStream() {

					@Override
					public boolean isReady() {
						return true;
					}

					@Override
					public void setWriteListener(WriteListener writeListener) {
					}

					@Override
					public void write(int b) {
						_baos.write(b);
					}

					@Override
					public void write(byte[] b, int off, int len) {
						_baos.write(b, off, len);
					}

				};
			}

			return _outputStream;
		}

		@Override
		public PrintWriter getWriter() {
			if (_writer == null) {
				_writer = new PrintWriter(
					new OutputStreamWriter(_baos, StandardCharsets.UTF_8), true);
			}

			return _writer;
		}

		private final ByteArrayOutputStream _baos = new ByteArrayOutputStream();
		private ServletOutputStream _outputStream;
		private PrintWriter _writer;

	}
}